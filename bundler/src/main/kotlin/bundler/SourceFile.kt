// SPDX-License-Identifier: CC0-1.0
package bundler

/** A top-level declaration. [receiver] is the text before the last dot, for extensions. */
data class Declaration(
    val name: String,
    val receiver: String?,
    val keyword: String,
    val visibility: Visibility,
    val isOperator: Boolean,
) {
    enum class Visibility { PUBLIC, INTERNAL, PRIVATE }

    val isType get() = keyword in TYPE_KEYWORDS

    companion object {
        val TYPE_KEYWORDS = setOf("class", "interface", "object", "typealias")
    }
}

/** A parsed source file: its header lines, body, declarations, and every identifier it mentions. */
class SourceFile(val name: String, text: String) {
    /** Without the byte order mark that some editors put first, which would hide an import on the first line. */
    val text: String = text.removePrefix("\uFEFF")
    val fileAnnotations: List<String>
    val imports: List<String>
    val packageName: String?
    val body: String
    val lexed: LexedSource = lex(this.text)
    val identifiers: Set<String>

    /**
     * Each public function's name, members' too, to the identifiers of its declared return type. Overloads merge.
     * An inferred return type is not seen; the library's SourceRulesTest checks this against the compiled classes.
     */
    val publicReturnTypes: Map<String, Set<String>>
    val declarations: List<Declaration>

    /** Imports that the header reader did not reach. The bundler would leave them in the middle of the output. */
    val strayImports: List<String>
    private val bodyStart: Int

    init {
        val text = this.text
        val header = readHeader(text, lexed.tokens)
        fileAnnotations = header.annotations
        imports = header.imports
        packageName = header.packageName
        // A `;` or a line comment after the last header item belongs to the header.
        var start = header.end
        if (start > 0) {
            while (start < text.length && (text[start] == ';' || text[start] != '\n' && text[start].isWhitespace())) start++
            lexed.comments.firstOrNull { it.first == start && text.startsWith("//", start) }?.let { start = it.last + 1 }
        }
        while (start < text.length && (text[start] == '\n' || text[start] == '\r')) start++
        bodyStart = start
        body = text.substring(start).trimEnd('\n', '\r')
        // Tokens of the header would make every `import x.y` look like a use of `y`.
        val bodyTokens = lexed.tokens.filter { it.start >= bodyStart }
        identifiers = bodyTokens.filter { it.isIdentifier }.mapTo(HashSet()) { it.text }
        declarations = parseTopLevel(bodyTokens)
        publicReturnTypes = publicFunctions(bodyTokens).groupBy { it.first }.mapValues { (_, overloads) -> overloads.flatMapTo(HashSet()) { it.second } }
        strayImports = bodyTokens.indices.filter { isStrayImport(bodyTokens, it) }.map { text.substring(bodyTokens[it].start).lineSequence().first().trim() }
    }

    /** `import` is an ordinary name elsewhere, so only `import name` that starts a line or follows a `;` counts. */
    private fun isStrayImport(tokens: List<Token>, i: Int): Boolean {
        val next = tokens.getOrNull(i + 1) ?: return false
        if (tokens[i].text != "import" || !tokens[i].isIdentifier || !next.isIdentifier) return false
        if ('\n' in text.substring(tokens[i].end, next.start)) return false
        val previous = tokens.getOrNull(i - 1) ?: return true
        return previous.text == ";" || '\n' in text.substring(previous.end, tokens[i].start)
    }

    /**
     * The body without comments, and without blank lines left behind. For `--strip-comments`.
     * A comment becomes a space, because it may be all that separates two tokens. Raw strings stay as they are.
     */
    fun bodyWithoutComments(): String {
        val end = bodyStart + body.length
        val kept = (lexed.comments.map { it to false } + lexed.rawStrings.map { it to true })
            .filter { (span, _) -> span.first >= bodyStart && !span.isEmpty() }
            .sortedBy { (span, _) -> span.first }
        val builder = StringBuilder()
        // Everything before this index of the output ends in a raw string, so its white space is content.
        var fixed = 0
        fun trimEnd() {
            while (builder.length > fixed && builder.last().isWhitespace()) builder.setLength(builder.length - 1)
        }
        fun appendCode(from: Int, to: Int) {
            for (i in from until to) {
                if (text[i] == '\n') {
                    trimEnd()
                    if (builder.isNotEmpty()) builder.append('\n')
                } else {
                    builder.append(text[i])
                }
            }
        }
        var position = bodyStart
        for ((span, isString) in kept) {
            appendCode(position, span.first)
            if (isString) {
                builder.append(text, span.first, span.last + 1)
                fixed = builder.length
            } else {
                builder.append(' ')
            }
            position = span.last + 1
        }
        appendCode(position, end)
        trimEnd()
        return builder.toString()
    }
}

private class Header(val annotations: List<String>, val packageName: String?, val imports: List<String>, val end: Int)

/** Reads file annotations, the package, and imports from [tokens], so comments and line breaks may appear anywhere. */
private fun readHeader(text: String, tokens: List<Token>): Header {
    val annotations = ArrayList<String>()
    val imports = ArrayList<String>()
    var packageName: String? = null
    var end = 0
    var i = 0

    fun textAt(index: Int) = tokens.getOrNull(index)?.text

    /** The token as written: the lexer drops the backquotes of a quoted name. */
    fun written(token: Token) = if (token.start > 0 && text[token.start - 1] == '`') "`${token.text}`" else token.text

    /** Reads `a.b.c` or `a.b.*` at [i]. */
    fun readPath(): String {
        val path = StringBuilder()
        while (i < tokens.size) {
            path.append(written(tokens[i++]))
            if (textAt(i) != ".") break
            path.append('.')
            i++
        }
        return path.toString()
    }

    while (i < tokens.size) {
        val token = tokens[i]
        val nameFollows = tokens.getOrNull(i + 1)?.isIdentifier == true
        when {
            token.text == ";" -> i++
            token.text == "@" && textAt(i + 1) == "file" && textAt(i + 2) == ":" -> {
                i += 3
                if (textAt(i) == "[") {
                    i = skipBalanced(tokens, i)
                } else {
                    readPath()
                    if (textAt(i) == "(") i = skipBalanced(tokens, i)
                }
                annotations += text.substring(token.start, tokens[i - 1].end)
            }
            token.isIdentifier && token.text == "package" && nameFollows -> {
                i++
                packageName = readPath()
            }
            token.isIdentifier && token.text == "import" && nameFollows -> {
                i++
                val path = readPath()
                if (textAt(i) == "as" && tokens.getOrNull(i + 1)?.isIdentifier == true) {
                    imports += "$path as ${written(tokens[i + 1])}"
                    i += 2
                } else {
                    imports += path
                }
            }
            else -> break
        }
        val last = tokens[i - 1]
        end = if (last.end < text.length && text[last.end] == '`') last.end + 1 else last.end
    }
    return Header(annotations, packageName, imports, end)
}

/** True if [name] is declared with `fun` inside braces, even if it is also declared at the top level. */
private val MODIFIERS = setOf(
    "public", "internal", "private", "protected", "inline", "operator", "infix", "tailrec", "external", "suspend",
    "const", "data", "value", "annotation", "enum", "sealed", "abstract", "open", "final", "expect", "actual", "fun", "lateinit",
)

/** Finds every public `fun` at any depth, with the identifiers of its declared return type. Internal and private ones are skipped. */
private fun publicFunctions(tokens: List<Token>): List<Pair<String, Set<String>>> {
    val found = ArrayList<Pair<String, Set<String>>>()
    for (i in tokens.indices) {
        if (tokens[i].text != "fun" || !tokens[i].isIdentifier || !isDeclarationKeyword(tokens, i)) continue
        if (tokens.getOrNull(i + 1)?.text == "interface" || modifiersOf(tokens, i).any { it == "private" || it == "internal" }) continue
        // The name is the identifier before the parameters' `(`, outside the type parameters.
        var j = i + 1
        var angle = 0
        while (j < tokens.size && !(angle == 0 && tokens[j].text == "(" && tokens[j].kind == Token.Kind.SYMBOL)) {
            if (tokens[j].text == "<") angle++
            if (tokens[j].text == ">") angle--
            j++
        }
        val name = tokens.getOrNull(j - 1)?.takeIf { it.isIdentifier }?.text ?: continue
        j = skipBalanced(tokens, j)
        val returnType = HashSet<String>()
        if (tokens.getOrNull(j)?.text == ":") {
            j++
            var depth = 0
            while (j < tokens.size) {
                val token = tokens[j]
                if (token.kind == Token.Kind.SYMBOL) {
                    when (token.text) {
                        "(", "<", "[" -> depth++
                        ")", ">", "]" -> depth--
                        "{", "}", "=" -> if (depth == 0) break
                    }
                } else if (token.isIdentifier) {
                    if (depth == 0 && token.text in DECLARATION_STARTS) break
                    returnType += token.text
                }
                j++
            }
        }
        found += name to returnType
    }
    return found
}

/** Words that start the next declaration, which ends a bodiless function's return type. */
private val DECLARATION_STARTS = setOf("fun", "val", "var", "class", "interface", "object", "override", "operator", "inline", "private", "internal")

/** Returns the index after the bracket group that opens at [open]. */
private fun skipBalanced(tokens: List<Token>, open: Int): Int {
    var depth = 0
    var j = open
    while (j < tokens.size) {
        val token = tokens[j]
        if (token.kind == Token.Kind.SYMBOL) {
            if (token.text == "(" || token.text == "[" || token.text == "{") depth++
            if (token.text == ")" || token.text == "]" || token.text == "}") depth--
        }
        j++
        if (depth == 0) break
    }
    return j
}

/** The modifiers before the keyword at [keywordIndex], skipping annotations. */
private fun modifiersOf(tokens: List<Token>, keywordIndex: Int): List<String> {
    val modifiers = ArrayList<String>()
    var back = keywordIndex - 1
    while (back >= 0) {
        val text = tokens[back].text
        if (text in MODIFIERS && tokens[back].isIdentifier) {
            modifiers += text
            back--
        } else if (tokens[back].isIdentifier && tokens.getOrNull(back - 1)?.text == "@") {
            back -= 2
        } else {
            break
        }
    }
    return modifiers
}

/** Finds declarations at bracket depth zero, without a full parser. */
private fun parseTopLevel(tokens: List<Token>): List<Declaration> {
    val declarations = ArrayList<Declaration>()
    var depth = 0
    var i = 0
    while (i < tokens.size) {
        val token = tokens[i]
        when (token.text) {
            "(", "[", "{", "\${" -> if (token.kind != Token.Kind.IDENTIFIER) depth++
            ")", "]", "}" -> if (token.kind != Token.Kind.IDENTIFIER) depth--
        }
        if (depth == 0 && token.isIdentifier && isDeclarationKeyword(tokens, i)) {
            val parsed = parseDeclaration(tokens, i)
            if (parsed != null) declarations += parsed
        }
        i++
    }
    return declarations
}

private fun isDeclarationKeyword(tokens: List<Token>, i: Int): Boolean {
    val previous = tokens.getOrNull(i - 1)?.text
    if (previous == "." || previous == "::") return false
    return when (tokens[i].text) {
        "fun" -> tokens.getOrNull(i + 1)?.text != "interface" && tokens.getOrNull(i + 1)?.text != "("
        "val", "var", "class", "interface", "typealias" -> true
        "object" -> tokens.getOrNull(i + 1)?.isIdentifier == true
        else -> false
    }
}

private fun parseDeclaration(tokens: List<Token>, keywordIndex: Int): Declaration? {
    val keyword = tokens[keywordIndex].text
    var visibility = Declaration.Visibility.PUBLIC
    var isOperator = false
    var back = keywordIndex - 1
    while (back >= 0) {
        val text = tokens[back].text
        if (text in MODIFIERS && tokens[back].isIdentifier) {
            if (text == "private") visibility = Declaration.Visibility.PRIVATE
            if (text == "internal") visibility = Declaration.Visibility.INTERNAL
            if (text == "operator") isOperator = true
            back--
        } else if (tokens[back].isIdentifier && tokens.getOrNull(back - 1)?.text == "@") {
            back -= 2
        } else {
            break
        }
    }

    var i = keywordIndex + 1
    // Skip `<T>` type parameters after `fun` or `val`.
    if (tokens.getOrNull(i)?.text == "<") {
        var angle = 0
        while (i < tokens.size) {
            if (tokens[i].text == "<") angle++
            if (tokens[i].text == ">") angle--
            i++
            if (angle == 0) break
        }
    }
    if (keyword in Declaration.TYPE_KEYWORDS) {
        val name = tokens.getOrNull(i)?.takeIf { it.isIdentifier } ?: return null
        return Declaration(name.text, null, keyword, visibility, false)
    }
    // The name is the last identifier before `(`, `:`, or `=`, and anything before it is the receiver.
    val start = i
    var angle = 0
    var nesting = 0
    var end = i
    while (end < tokens.size) {
        val text = tokens[end].text
        if (tokens[end].kind == Token.Kind.SYMBOL) {
            if (text == "<") angle++
            if (text == ">") angle--
            if (angle == 0 && nesting == 0 && (text == ":" || text == "=" || text == "{")) break
            if (angle == 0 && nesting == 0 && text == "(" && !isFunctionTypeReceiver(tokens, end)) break
            if (text == "(") nesting++
            if (text == ")") nesting--
        }
        end++
    }
    if (end == start) return null
    val nameToken = tokens[end - 1]
    if (!nameToken.isIdentifier) return null
    val receiver = if (end - start >= 3) tokens.subList(start, end - 2).joinToString("") { it.text } else null
    return Declaration(nameToken.text, receiver, keyword, visibility, isOperator)
}

/** True for the `(` of `fun ((Int) -> Int).name()`, which only opens a function-type receiver right after the keyword. */
private fun isFunctionTypeReceiver(tokens: List<Token>, index: Int): Boolean =
    tokens.getOrNull(index - 1)?.text.let { it == "fun" || it == ">" && index >= 2 && tokens[index - 2].text == "<" }
