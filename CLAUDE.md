# ac-primitive-collections-kt

AtCoder 用の、ボクシングしない Kotlin プリミティブコレクションです。個人で使うためのもので、最終目標は次回の言語アップデートでのジャッジへのインストールです。それまでは貼り付けで提出します。

## 最初に読むもの

- 設計と計画: `docs/PLAN.md`。現在地は「Phase 5 の進捗」、Phase 2 で積んだ作業は「Phase 2 の進捗」の下の「積んである作業」、未確認事項は §15 にあります。次に何をするかは指示を受けて決めます。指示なしに着手しません。
- AtCoder での実測: `docs/judge-env.md`
- 生存変異の確認: `docs/mutation-review.md`

## コードの場所

- `templates/`、`test-templates/`: 編集するのはここです。`generated/` を直接編集してはいけません。
- `generated/`: 生成物をコミットします。ビルドはここから行います。生成する型は `build-logic/src/main/kotlin/codegen/Codegen.kt` の `GENERATED_TYPES` と `PAIRS` で決まります。今は、単一型のテンプレートが Int、Long、Double、Char、ペアのテンプレートはコレクションごとの組み合わせ(`PAIRS`。ペアヒープは K: Int, Long, Double × V: Int, Long, Obj、`HashMap` は K: Int, Long, Char, Double, Obj × V: Int, Long, Double, Obj で Obj-Obj を除く、`TreeMap` は K: Int, Long, Double, Char × V: Int, Long, Double, Obj)です。`MinHeap` を名前に含むテンプレートからは `MaxHeap` も生成され、単一型なら Int、Long、Double だけで生成されます(`HEAP_TYPES`)。`CsrGraph` を名前に含むテンプレートは、辺の重みの型として Int と Long だけで生成されます(`GRAPH_TYPES`。重みなしの `CsrGraph.kt` は手書き)。名前に `VType` を含み `KTypeVType` で始まらないテンプレート(`KTypeListMapToVType`)は、異なる型の組ごとに生成されます。`templates/` は Int 版として `check` でコンパイルされます(`#if` と `#else` の両方が有効になるので、同じ宣言を両方に書けません)。`test-templates/` は展開して初めてコンパイルされます。
- `e2e/usage/*/`: `Main.kt`、`expected.txt`、任意の `input.txt` を置くと E2E の対象になります。
- `e2e/experiments/`: AtCoder に貼って測る比較用のコードです。

## 検証

JDK は Gradle が 23 を選びます(`gradle/gradle-daemon-jvm.properties`)。

```sh
./gradlew generateSources                    # templates/ を変更したら実行
./gradlew check koverVerify :build-logic:test --continue
./gradlew pitest                             # 続けて pitestBaseline が、生存変異を docs/mutation-review.md の表と照合
./e2e/run-e2e.sh                             # Docker が必要。ジャッジ再現環境で貼り付けと jar の両方
reuse lint                                   # 未導入なら venv に pip install 'reuse[charset-normalizer]'
```

ボクシング、確保量、分岐カバレッジ 100%、メソッド長、禁止パターンは `check koverVerify` に含まれます。JMH の値は arm64 なので、判断には使いません(§7.6)。

## 提出

- 解答用プロジェクトは `/Users/daiki/IdeaProjects/atcoder`(git 管理外)です。このリポジトリを `includeBuild` しています。提出コードは `./submit` でクリップボードに入ります。
- `./submit -p` は練習用で、今の作業状態からバンドルします。
- `./submit`(コンテスト用)は、チェックアウトの状態にかかわらず、`origin` にある最新のタグ(`v` と数字だけのもの)からバンドルします。今の最新は `v0.7.0`(Int、Long、Double、Char の `List`、`SubList`、`Deque`、型変換、配列拡張と、ペアヒープ 18 クラス、Int、Long、Double の単純ヒープとインデックス付きヒープ 12 クラス、`HashSet` 4 クラス、`HashMap` 19 クラス、`TreeSet` 4 クラス、`TreeMap` 16 クラス、`TreeMultiset` 4 クラス、`IntPair`、`FixedBitSet`、`FastSet`、`CsrGraph` 3 クラス)です。ネットワークが必要です。手元の実行は作業ツリーのライブラリを使うので、提出と差があれば警告が出ます。バンドラ自体は今の作業ツリーのものが動きます。
- コードテストのページは https://atcoder.jp/contests/abc340/custom_test などです。終了済みのコンテストのものを使います。ファイルは次のように作ります。

  ```sh
  ./bundle -p -o <出力先>.kt e2e/experiments/compare-priorityqueue/Main.kt
  ```

## ルール

- 依頼するときは、理由と、実行するコマンド、開くページ、提出するものを具体的に書きます。
- AtCoder での手作業は、判断が変わるときだけ、最小の回数で依頼します。先に Docker のジャッジ再現環境(`e2e/judge`)で確認します。
- ジャッジの判断は AtCoder の実測で行います。手元や Docker(エミュレーション)の値をジャッジの値として報告してはいけません。
- コミット、push、タグは許可を得てから行います。タグは参照 URL の根拠なので、付け替えも削除もしません。タグを push すると、CI がゲートを通したあとに GitHub のリリースを作り、jar を公開します(`docs/PLAN.md` のリリース手順)。
- PR は `gh` で作成できます。コミットや push と同じく、許可を得てから行います。作業はブランチで行い、`main` に直接 push しません。
- 文書は日本語で書き、結果と決定を `docs/` に残します。
