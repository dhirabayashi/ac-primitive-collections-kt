# 変異テストの確認記録

`./gradlew pitest` で生存した変異を 1 件ずつ確認した記録です(§7.1)。

## 結果(最新: `IntPair` を追加)

2026-12-31 に、手書きの `IntPair.kt` を加えて実行した結果です(テストを足した後の、全体の実行)。`pitestBaseline` は通りました。`IntPair` の変異は 14 件で、すべて検出しています。

1 回目の全体の実行では、`getPacked` の変異 1 件が `NO_COVERAGE` でした。Kotlin は中の `Long` を直接読むので、このゲッターはどのテストからも呼ばれていませんでした。`theGetterOfABoxedPairReturnsTheLong` を足して検出しています。

| 状態 | 件数 |
|---|---|
| KILLED | 16160 |
| TIMED_OUT(検出扱い) | 460 |
| MEMORY_ERROR(検出扱い) | 65 |
| RUN_ERROR(検出扱い) | 2 |
| SURVIVED | 821 |
| スコア | 95.31%(参考値。ゲートには使わない) |

**件数は、手元の負荷で変わります。** 1 回目は `TIMED_OUT` が 721 件、`SURVIVED` が 635 件でした。1 回目の後に足したのは `IntPair` のテストだけなので、ほかのクラスの差は実行環境によるものです。どちらの実行も負荷平均が 8 コアに対して 150 を超えていました。時間切れは検出に数えるので、負荷が高いと生存変異を見逃すことがあります。2 回目は、並列数を 8 から 6 に、GC を 1 スレッドに減らしました(コマンドでの一時的な指定で、`build.gradle.kts` は変えていません)。

### `IntPair` を加える前の実行(`CsrGraph` 3 クラスを追加)

2026-12-30 に、手書きの `CsrGraph.kt` と、`KTypeCsrGraph.kt` から生成した `IntCsrGraph`、`LongCsrGraph` を加えて実行した結果です(テストを足した後の、全体の実行)。

先にグラフだけに絞って実行し、生存した 3 件を確認しました。どれも `addEdge` です。1 件は `from >= vertexCount` を `>` にする変異で、テストの不足でした。誤った辺を受け付けても、後の構築で同じ種類の例外が出るので見逃していました。`aRejectedEdgeIsNotAdded` に検査を足して検出しています。もう 1 件は拡張の条件を否定する変異で、結果は正しいまま毎回コピーしていました。拡張後の大きさを配列の大きさから計算するように実装を変え、検出できるようにしました。残りの 1 件は結果に影響しないと確認し、「確認済みの生存変異」の表に足しました。

| 状態 | 件数 |
|---|---|
| KILLED | 16146 |
| TIMED_OUT(検出扱い) | 568 |
| MEMORY_ERROR(検出扱い) | 4 |
| SURVIVED | 776 |
| スコア | 95.56%(参考値。ゲートには使わない) |

### `CsrGraph` を加える前の実行(`FastSet` を追加)

2026-12-30 に、手書きの `FastSet.kt` を加えて実行した結果です(テストを足した後の、全体の実行)。

先に `FastSet` だけに絞って実行し、生存した 5 件を確認しました。2 件はテストの不足でした。1 件は `above` の `value >= limit` を `>` にする変異で、`limit` と値がどちらも `Int.MAX_VALUE` のときに `value + 1` があふれ、先頭の要素を返す誤りです。もう 1 件は `hashCode` の `31 * limit` を除算にする変異で、`limit` が 0 のときに例外になる誤りです。`theLargestLimitWorks` と `aLimitOfZeroHoldsNothing` に検査を足して検出しています。残りの 3 件は結果に影響しないと確認し、「確認済みの生存変異」の表に足しました。

| 状態 | 件数 |
|---|---|
| KILLED | 16042 |
| TIMED_OUT(検出扱い) | 586 |
| MEMORY_ERROR(検出扱い) | 2 |
| SURVIVED | 759 |
| スコア | 95.64%(参考値。ゲートには使わない) |

### `FastSet` を加える前の実行(`FixedBitSet` を追加)

2026-12-30 に、手書きの `FixedBitSet.kt` を加えて実行した結果です(テストを足した後の、全体の実行)。

先に `FixedBitSet` だけに絞って実行し、生存した 5 件を確認しました。1 件は、反復の `hasNext` の `next < 0` を `<= 0` にする変異で、テストの不足でした。`hasNext` が `true` を返した後に位置 0 のビットを消すと、`nextInt` が約束した値を返さなくなる誤りです。`aPromisedBitIsReturnedEvenIfItIsClearedFirst` を足して検出しています。残りの 4 件は結果に影響しないと確認し、「確認済みの生存変異」の表に足しました。

| 状態 | 件数 |
|---|---|
| KILLED | 15849 |
| TIMED_OUT(検出扱い) | 585 |
| MEMORY_ERROR(検出扱い) | 1 |
| SURVIVED | 758 |
| スコア | 95.59%(参考値。ゲートには使わない) |

### `FixedBitSet` を加える前の実行(`TreeMultiset` 4 クラスを追加)

2026-12-28 に、`TreeMultiset`(`KTypeTreeMultiset.kt`、`KTypeTreeMultisetConversions.kt`)を加えて実行した結果です(レビューの指摘でテストを足した後の実行)。`TreeSupport.kt` にも、重複込みの個数を回転で直す処理を足しています。

`TreeMultiset` の生存変異は、本体が Int 4 件、Long 7 件、Char 4 件、Double 1 件、変換が 2 件(`Double` には範囲の変換がない)です。すべて結果に影響しないと確認し、「確認済みの生存変異」の表に足しました。`add` の `<` を `<=` にする変異は 4 クラスとも生存ではありませんでしたが、`TIMED_OUT` になったクラスがあり、等価なので、環境によって生存しうるものとして表に含めました。

`copy()` が配列を写さずに共有する誤りは、PIT の変異の対象外です。レビューで、`count` の共有をテストが見逃すことがわかったので、`assertSet` で値の種類の数と木の不変条件も確かめるようにしました。手で同じ誤りを入れ、検出できることを確認しています。

| 状態 | 件数 |
|---|---|
| KILLED | 15568 |
| TIMED_OUT(検出扱い) | 671 |
| MEMORY_ERROR(検出扱い) | 3 |
| SURVIVED | 662 |
| スコア | 96.08%(参考値。ゲートには使わない) |

### `TreeMultiset` を加える前の実行(`TreeMap` 16 クラスを追加)

2026-12-28 に、`TreeMap`(`KTypeVTypeTreeMap.kt`、`KTypeVTypeTreeMapConversions.kt`)を加えて実行した結果です(1 回の実行)。

`TreeMap` の生存変異は 48 件、8 種類で、すべて等価だと確認し、「確認済みの生存変異」の表に足しました。どれも `TreeSet` で確認したものと同じ形です。変換には生存変異がありません。同じ変異がクラスによって `SURVIVED` と `TIMED_OUT` のどちらにもなるので、16 クラスをまとめて、どのクラスでも `KILLED` にならなかった変異も調べました。上の 8 種類のほかは 3 種類(`kthNode` の範囲検査を消す、`nextNode` の条件の反転、`nodeBelow` の乗算を除算に)で、16 クラスとも `TIMED_OUT` です。探索や反復が終わらなくなる変異なので、正しい検出です。

| 状態 | 件数 |
|---|---|
| KILLED | 14445 |
| TIMED_OUT(検出扱い) | 591 |
| MEMORY_ERROR(検出扱い) | 3 |
| SURVIVED | 666 |
| スコア | 95.76%(参考値。ゲートには使わない) |

### `TreeMap` を加える前の実行(`TreeSet` 4 クラスを追加)

2026-12-27 に、`TreeSet`(`KTypeTreeSet.kt`、`KTypeTreeSetConversions.kt`)と `TreeSupport.kt` を加えて実行した結果です(テストを足した後の 2 回目の実行)。

1 回目の実行で、反復のスタックを使い回す条件(`takeStack` の `spare.size < path.size`)を反転する変異が生き残りました。小さい集合で使ったスタックを、大きくなった後に使って範囲外に書く誤りで、テストの不足でした。`aStackFromASmallerSetIsNotReused` を足して検出しています。

残りはすべて等価だと確認し、「確認済みの生存変異」の表に足しました。生存変異は、本体が Int 9 件、Long 8 件、Char 6 件、Double 5 件、変換が 2 件(`Double` には範囲の変換がない)、`TreeSupport.kt` が 1 件です。

| 状態 | 件数 |
|---|---|
| KILLED | 10449 |
| TIMED_OUT(検出扱い) | 456 |
| MEMORY_ERROR(検出扱い) | 4 |
| SURVIVED | 628 |
| スコア | 94.56%(参考値。ゲートには使わない) |

### `TreeSet` を加える前の実行(`HashMap` 19 クラスを追加)

2026-12-22 に、`HashMap`(`KTypeVTypeHashMap.kt`、`KTypeVTypeHashMapConversions.kt`)を加えて実行した結果です(テストを足した後の 2 回目の実行)。

1 回目の実行で、次の 2 件はテストの不足だったので、テストを足して検出しています。

- `isNotEmpty` が常に `true` を返す変異: 空のマップで `isNotEmpty()` を確かめていなかった
- `containsKey` の `>= 0` を `> 0` にする変異(19 クラス中 15 クラスで生存): キーが表のスロット 0 にあるときの `containsKey` を確かめていなかった。`noSlotIsSkipped` で、スロットを返す探索をすべてスロット 0 でも確かめるようにし、差分テストでも `isNotEmpty` と `containsKey` をモデルと比べるようにした

残りはすべて等価だと確認し、「確認済みの生存変異」の表に足しました。生存変異は、`HashMap` の本体が 19 クラスとも 5 件、変換が 0 件です。

| 状態 | 件数 |
|---|---|
| KILLED | 9352 |
| TIMED_OUT(検出扱い) | 428 |
| MEMORY_ERROR(検出扱い) | 2 |
| SURVIVED | 585 |
| スコア | 94.36%(参考値。ゲートには使わない) |

### `HashMap` を加える前の実行(`HashSet` 4 型を追加)

2026-12-18 に、`HashSet`(`KTypeHashSet.kt`、`KTypeHashSetConversions.kt`)と `HashSupport.kt` を加えて実行した結果です(テストを足した後の 2 回目の実行)。

1 回目の実行で、反復の `slot >= 0` を `> 0` にする変異が `joinToString`、`intersect`、`containsAll` で生き残りました。最初の要素が表のスロット 0 にあるときに全体を読み飛ばす誤りで、テストの不足でした。スロット 0 と最後のスロットの両方に要素を置くテスト(`noSlotIsSkipped`)を足して検出しています。

残りはすべて等価だと確認し、「確認済みの生存変異」の表に足しました。生存変異は、`HashSet` の本体が 4 型とも 5 件、変換が 2 件(`Double` には範囲の変換がない)、`HashSupport.kt` が 1 件です。

| 状態 | 件数 |
|---|---|
| KILLED | 6356 |
| TIMED_OUT(検出扱い) | 247 |
| MEMORY_ERROR(検出扱い) | 3 |
| SURVIVED | 499 |
| スコア | 92.98%(参考値。ゲートには使わない) |

### `HashSet` を加える前の実行(単純ヒープ 6 クラス、インデックス付きヒープ 6 クラス、配列拡張 4 ファイルを追加)

2026-11-10 に、単純ヒープ(`KTypeMinHeap.kt`)、インデックス付きヒープ(`KTypeIndexedMinHeap.kt`)、配列拡張(`KTypeArrayExtensions.kt`)を加えて実行した結果です(テストを足した後の 2 回目の実行)。

1 回目の実行で表にない生存変異を確認し、次の 5 件はテストの不足だったので、テストを足して検出しています。

- `dedupe` の `n < 2` を `<= 2` にする変異: 2 要素で等しい配列(`[7, 7]`)のテストがなく、2 を返す誤りを見逃していた
- 単純ヒープの `addAll` の範囲検査を消す変異、インデックス付きヒープの `checkIndex` の境界の変異: 代わりに `arraycopy` や配列の参照が投げる `ArrayIndexOutOfBoundsException` は `IndexOutOfBoundsException` の子クラスなので、`assertFailsWith` が通っていた。例外のクラスが `IndexOutOfBoundsException` そのものであることも確かめるようにした
- 単純ヒープの `addAll(heap)` の容量の境界: ちょうど収まるときに伸ばさないことを確かめていなかった
- インデックス付きヒープの `clear` の境界: 満杯のヒープを `clear` するテストがなかった(満杯のときは範囲外を読む)

残りはすべて等価だと確認し、「確認済みの生存変異」の表に足しました。1 クラスあたりの生存変異は、単純ヒープが 14 件(`Max` は逆順の交換の 1 件を足して 15 件)、インデックス付きヒープが 10 件、配列拡張が 1 件で、型による違いはありません。`KTypeListSort.kt` から `KTypeComparator.kt` に移したマージソートの生存変異は、移す前と同じ 3 行の範囲です(`Int`、`Double`、`Char` は 7 件、`Long` は 6 件。`build/reports/pitest/mutations.xml` を集計して確認)。

| 状態 | 件数 |
|---|---|
| KILLED | 5703 |
| TIMED_OUT(検出扱い) | 224 |
| MEMORY_ERROR(検出扱い) | 4 |
| SURVIVED | 474 |
| スコア | 92.60%(参考値。ゲートには使わない) |

### 単純ヒープ、インデックス付きヒープ、配列拡張を加える前の実行(4 型の `List`、`SubList`、型変換、`Deque`、ペアヒープ 18 クラス)

2026-11-08 に、`Deque` 4 型と変換 4 ファイルを加えて実行した結果です(テストを足した後の 2 回目の実行)。`Deque` の生存変異は、`IntDeque` などの本体が 4 型とも同じ 14 件、`Conversions` が 2 件です(`Double` には範囲の変換がない)。1 回目の実行では `Conversions` が 3 件で、1 要素の昇順の範囲(`7..7`)を `addAll` するテストがなかったために、`first <= last` の境界の変異が生き残っていました。テストを足して検出しています。残りはすべて等価だと確認し、「確認済みの生存変異」の表に足しました。それ以外のクラスの生存変異は、表の範囲に収まっています(`pitestBaseline` で確認)。

| 状態 | 件数 |
|---|---|
| KILLED | 4289 |
| TIMED_OUT(検出扱い) | 189 |
| MEMORY_ERROR(検出扱い) | 2 |
| SURVIVED | 302 |
| スコア | 93.68%(参考値。ゲートには使わない) |

### `Deque` を加える前の実行(4 型の `List`、`SubList`、型変換、ペアヒープ 18 クラス)

2026-11-08 の 1 回目の実行の結果です。ゲートを変えた後の 2 回目の実行では、TIMED_OUT が 149 件、SURVIVED が 251 件になりました(`docs/mutation-gate.md` §5)。生存変異は、3 回の実行のどれでも「確認済みの生存変異」の表に収まっています(2 回目と 3 回目は `pitestBaseline` で確認)。

| 状態 | 件数 |
|---|---|
| KILLED | 3426 |
| TIMED_OUT(検出扱い) | 151 |
| MEMORY_ERROR(検出扱い) | 3 |
| SURVIVED | 249 |
| スコア | 93.50%(参考値。ゲートには使わない) |

ペアヒープの生存変異は 18 クラスとも同じ 10 件で、キーの型、値の型、向きによる違いはありません(`mutations.xml` を集計して確認)。`List`、`SubList`、ソートの生存変異は 4 型とも「確認済みの生存変異」の表の箇所に収まり、新しく追加した `KeySort.kt` には生存変異がありません。`List` の件数は 6〜12 件(`Long` 6、`Double` 7、`Int` 11、`Char` 12)と型で異なりますが、同じ変異が型や実行によって `SURVIVED` と `TIMED_OUT` のどちらにもなるためです。この実行では、`removeLast` の `modCount++` が `LongList` と `CharList` では `SURVIVED`、`IntList` と `DoubleList` では `TIMED_OUT` でした。`removeAt` の境界の変異は、`IntList` と `CharList` では `SURVIVED`、`LongList` と `DoubleList` では `TIMED_OUT` でした。そのためスコアも実行ごとに少し変わります(同じコードで 0.1 ポイント程度)。

**ゲートは検出率ではなく、下の「確認済みの生存変異」の表です**(2026-11-08 に変更。経緯は `docs/mutation-gate.md`)。等価変異は生成したクラスの数だけ数えられるので、検出率はテストの質と関係なく、クラスが増えるほど下がります。新しい生存変異が出たら、テストを足すか、等価だと確認して表に足します。`modCount++` の変異を消すためだけに `modCount` の値を検査するテストは、実装の細部に縛られるだけなので追加していません。

## PIT の対象外

- **inline 関数の本体**(`forEach`、`map`、`fold`、`removeIf`、`sortByLong`、`mapToLong` など): 実行されるのは呼び出し側に展開されたコピーなので、元のメソッドを変異させても観測できません。代わりに差分テストと分岐カバレッジ 100% で確認します。**変異テストで確かめられていない部分**であり、残るリスクとして扱います。
- `kotlin.jvm.internal` の呼び出し: コンパイラが生成する null 検査です。

## 確認済みの生存変異

**この表はゲートの正本です。** `./gradlew pitest` の後に `pitestBaseline` が動き、検出されなかった変異(`detected="false"`)を表と照合します。表にない変異が 1 件でもあるか、1 つの生成クラスで件数が「上限」を超えると失敗します。照合の仕組みと、この形にした理由は `docs/mutation-gate.md` にあります。

照合に使うのは、テンプレート、メソッド、ミューテータ、説明、上限の 5 列です。

- **テンプレート:** 生成ファイルの 2 行目のヘッダから取ります。ペアヒープの 18 クラスは `KTypeVTypeMinHeap.kt` の 1 行で表します。手書きのファイルは、ファイル名をそのまま書きます。
- **メソッド:** 型名を `KType`、`VType` に戻した名前です(`mergeSortLong` は `mergeSortKType`)。1 つのセルに複数書けて、それぞれに同じ上限が付きます。
- **説明:** PIT の説明をそのまま書きます。値の型の語(`integer`、`long` など)は変えません。生成したクラスの名前だけは、テンプレートの名前に戻して書きます。
- **上限:** 1 つの生成クラスで生き残ってよい件数です。型ごとの件数の違いは、`SURVIVED` と `TIMED_OUT` の差によるものなので、型の最大値を書きます。

「変異」の列にある行番号は、`generated/main/kotlin/ac_primitive_collections/` の `Int` 版のものです。照合には使いません。`Long`、`Double` の `List` も同じ行で、`Char` は `sum` がない分だけ以降の行がずれます。

| テンプレート | メソッド | ミューテータ | 説明 | 上限 | 変異 | 判定の理由 |
|---|---|---|---|---|---|---|
| `KTypeList.kt` | `add`、`clear`、`finishRemoveIf`、`openGap`、`removeLast`、`removeRange`、`swapRemove`、`truncate` | `MathMutator` | `Replaced integer addition with subtraction` | 1 | `modCount++` を `modCount--` に(73、205、191、739、129、145、154、200 行) | `modCount` は変化の有無だけを比較するので等価 |
| `KTypeList.kt` | `add` | `MathMutator` | `Replaced long addition with subtraction` | 1 | `n + 1L` を `n - 1L` に(70 行) | `grow` は容量満杯のときだけ呼ばれ、`nextCapacity` は最低でも 1.5 倍(下限 8)を返すので結果が同じ |
| `KTypeList.kt` | `removeAt` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `index >= length` を `>` に(116 行) | `index == length` は続く `removeRange` の範囲検査で同じ例外になる |
| `KTypeList.kt` | `resize` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `newSize <= old` を `<` に(221 行) | 等しいときは長さ 0 の `openGap` になり、何も起きない |
| `KTypeList.kt` | `reverse` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `i < j` を `<=` に(331 行) | 中央の要素を自分自身と交換するだけ |
| `KTypeList.kt` | `shuffle` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `i > from` を `>=` に(346 行) | 乱数の消費が 1 回増えるだけで、交換は自分自身と。分布は変わらない |
| `KTypeListConversions.kt` | `addAll` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 2 | コンパイラが生成する `step > 0` を `>= 0` に、`step < 0` を `<= 0` に(44 行) | プログレッションの `step` は 0 にならないので等価 |
| `KTypeSubList.kt` | `binarySearch` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `found >= 0` を `>` に(80 行) | `found == 0` は `offset == 0` のときだけで、両方の式が 0 になる |
| `KTypeComparator.kt` | `mergeSortKType` | `MathMutator` | `Replaced integer subtraction with addition` | 1 | `to - from` を `to + from` に(77 行) | `n` は作業領域の大きさと打ち切りの判定にのみ使う。実際の添字は `to` で制限されるので結果は同じ(余分な確保のみ) |
| `KTypeComparator.kt` | `mergeSortKType` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 5 | 挿入ソートとマージの境界(80、85、96 行)、作業領域の計算の境界(89 行)、打ち切りの境界(101 行) | 挿入ソートとマージはラン長が 1 違うだけで結果は同じ。作業領域は大きくなるだけ。打ち切りは何もしないパスが 1 回増えるだけ |
| `KTypeComparator.kt` | `mergeKType` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `<= 0` を `< 0` に(マージ省略の判定、121 行) | 省略しなくても安定マージの結果は同じ |
| `KTypeDeque.kt` | `addFirst`、`addLast`、`finishAdd`、`removeFirst`、`removeLast`、`removeAt`、`clear`、`minusAssign` | `MathMutator` | `Replaced integer addition with subtraction` | 1 | `modCount++` を `modCount--` に(75、83、127、135、143、169、183、317 行) | `KTypeList` と同じく、`modCount` は変化の有無だけを比較するので等価 |
| `KTypeDeque.kt` | `removeAt` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 2 | 前を詰めるループの `i > 0` を `>= 0` に(156 行)、後ろを詰めるループの `i < length - 1` を `<=` に(163 行) | 1 回多い代入は、削除後に要素の範囲の外になる位置(先頭の 1 つ前、末尾の 1 つ後)にだけ書く |
| `KTypeDeque.kt` | `rotate` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | 回す向きを選ぶ `right <= n - right` を `<` に(212 行) | 右に `d` 回と左に `size - d` 回は同じ結果になる。変わるのは動かす回数だけ |
| `KTypeDeque.kt` | `rotate` | `MathMutator` | `Replaced integer subtraction with addition` | 1 | 同じ条件の `n - right` を `n + right` に(212 行) | 同上 |
| `KTypeDeque.kt` | `rotate` | `NegateConditionalsMutator` | `negated conditional` | 1 | 同じ条件を反転(212 行) | 同上 |
| `KTypeDeque.kt` | `plus` | `MathMutator` | `Replaced long addition with subtraction` | 1 | `plus(other)` の `length + other.length` を `length - other.length` に(276 行) | 確保が小さくなるだけで、続く `addAll` が必要な分だけ拡張する |
| `KTypeDequeConversions.kt` | `addAll` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 2 | コンパイラが生成する `step > 0` を `>= 0` に、`step < 0` を `<= 0` に(48 行) | `KTypeListConversions.kt` と同じ。プログレッションの `step` は 0 にならないので等価 |
| `KTypeVTypeMinHeap.kt` | `add`、`removeFirst`、`replaceFirst`、`clear` | `MathMutator` | `Replaced integer addition with subtraction` | 1 | `modCount++` を `modCount--` に | `KTypeList` と同じく、`modCount` は変化の有無だけを比較するので等価 |
| `KTypeVTypeMinHeap.kt` | `add` | `MathMutator` | `Replaced long addition with subtraction` | 1 | `n + 1L` を `n - 1L` に | `KTypeList` の `add` と同じ理由で結果が同じ |
| `KTypeVTypeMinHeap.kt` | `removeFirst` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `last > 0` を `>= 0` に | 空になるときの `siftDown` は、先頭に自分自身を書き戻すだけ。`Obj` ではその後に同じ位置を `null` にする |
| `KTypeVTypeMinHeap.kt` | `siftUp` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | 比較の `<` を `<=` に | 等しいキーの間の順序だけが変わる。この順序は不定と定めている。`Double` の等しさは全順序で判定する |
| `KTypeVTypeMinHeap.kt` | `siftDown` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 3 | 比較の `<` を `<=` に(2 件)、子の範囲の `>` を `>=` に(1 件) | 比較は `siftUp` と同じ理由。子の範囲は、ちょうど 4 個のときはどちらの式も同じ値になる |
| `KTypeMinHeap.kt` | `add`、`removeRoot`、`replaceFirst`、`clear`、`settleAppended` | `MathMutator` | `Replaced integer addition with subtraction` | 1 | `modCount++` を `modCount--` に(51、108、117、123、94 行) | `KTypeList` と同じく、`modCount` は変化の有無だけを比較するので等価 |
| `KTypeMinHeap.kt` | `add` | `MathMutator` | `Replaced long addition with subtraction` | 1 | `n + 1L` を `n - 1L` に(48 行) | `KTypeList` の `add` と同じ理由で結果が同じ |
| `KTypeMinHeap.kt` | `settleAppended` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | 作り直すかの判定 `end - old >= old` の `>=` を `>` に(85 行) | 作り直しと 1 つずつ上に移す方法のどちらでも正しいヒープになる。変わるのは計算量だけ |
| `KTypeMinHeap.kt` | `settleAppended` | `NegateConditionalsMutator` | `negated conditional` | 1 | 同じ判定の否定(85 行) | 上と同じ理由 |
| `KTypeMinHeap.kt` | `settleAppended` | `MathMutator` | `Replaced integer subtraction with addition` | 1 | `end - old` を `end + old` に(85 行) | 常に作り直すことになるだけで、結果は同じ |
| `KTypeMinHeap.kt` | `removeRoot` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `last > 0` を `>= 0` に(107 行) | 空になるときの `siftDown` は、先頭に自分自身を書き戻すだけ |
| `KTypeMinHeap.kt` | `siftUp` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | 比較の `<` を `<=` に(208 行) | 等しい値の間の順序だけが変わる。等しい値は区別できない(`Double` は全順序で等しいもの) |
| `KTypeMinHeap.kt` | `siftDown` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 3 | 比較の `<` を `<=` に(228、231 行)、子の範囲の `>` を `>=` に(224 行) | 比較は `siftUp` と同じ理由。子の範囲は、ちょうど 4 個のときはどちらの式も同じ値になる |
| `KTypeMinHeap.kt` | `toSortedArray` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `Max` だけにある逆順の `i < j` を `<=` に(`IntMaxHeap.kt` の 155 行) | 中央の要素を自分自身と交換するだけ |
| `KTypeIndexedMinHeap.kt` | `set`、`decreaseKey`、`increaseKey`、`removeAt`、`clear` | `MathMutator` | `Replaced integer addition with subtraction` | 1 | `modCount++` を `modCount--` に(79、87、95、205、122 行) | `KTypeList` と同じく、`modCount` は変化の有無だけを比較するので等価 |
| `KTypeIndexedMinHeap.kt` | `changeKey` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `<` を `<=` に(195 行) | 同じキーへの変更で、`siftDown` の代わりに `siftUp` を呼ぶ。どちらも動かさない |
| `KTypeIndexedMinHeap.kt` | `siftUp` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | 比較の `<` を `<=` に(216 行) | 等しいキーの間の順序だけが変わる。この順序は不定と定めている |
| `KTypeIndexedMinHeap.kt` | `siftDown` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 3 | 比較の `<` を `<=` に(242、245 行)、子の範囲の `>` を `>=` に(238 行) | `KTypeVTypeMinHeap.kt` の `siftDown` と同じ理由 |
| `KTypeArrayExtensions.kt` | `nextPermutation` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | 末尾の反転の `lo < hi` を `<=` に(154 行) | 中央の要素を自分自身と交換するだけ |
| `KTypeHashSet.kt` | `add`、`remove`、`rehash`、`clear` | `MathMutator` | `Replaced integer addition with subtraction` | 1 | `modCount++` を `modCount--` に(73、88、120、135 行) | `KTypeList` と同じく、`modCount` は変化の有無だけを比較するので等価 |
| `KTypeHashSet.kt` | `addAll` | `VoidMethodCallMutator` | `removed call to ac_primitive_collections/KTypeHashSet::ensureCapacity` | 1 | `addAll(other)` の事前の拡張を消す(164 行) | 続く `add` が必要な分だけ拡張する。変わるのは拡張の回数だけ |
| `KTypeHashSetConversions.kt` | `addAll` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 2 | コンパイラが生成する `step > 0` を `>= 0` に、`step < 0` を `<= 0` に(51 行) | `KTypeListConversions.kt` と同じ。プログレッションの `step` は 0 にならないので等価 |
| `HashSupport.kt` | `nextHashSalt` | `MathMutator` | `Replaced long addition with subtraction` | 1 | ソルトを足す代わりに引く(`HashSupport.kt` の 52 行) | 符号が逆になるだけで、表ごとに違うことは変わらない |
| `KTypeTreeSet.kt` | `add`、`removeNode`、`clear` | `MathMutator` | `Replaced integer addition with subtraction` | 1 | `modCount++` を `modCount--` に(145、213、226 行) | `KTypeList` と同じく、`modCount` は変化の有無だけを比較するので等価 |
| `KTypeTreeSet.kt` | `contains`、`add`、`remove` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `value < key` を `<=` に(119、135、184 行) | 等しいときは直前の `==` の判定で抜けているので、ここには来ない |
| `KTypeTreeSet.kt` | `newNode` | `MathMutator` | `Replaced long addition with subtraction` | 1 | `node + 1L` を `node - 1L` に(155 行) | `KTypeList.kt` の `add` と同じ。`grow` は満杯のときだけ呼ばれ、`treeCapacity` は 1.5 倍(下限 8)を返すので結果が同じ |
| `KTypeTreeSet.kt` | `removeKth` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `i < before` を `<=` に(366 行) | 等しいときは直前の `i == before` の判定で抜けているので、ここには来ない |
| `KTypeTreeSet.kt` | `takeStack` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `spare.size < path.size` を `<=` に(399 行) | 取っておいたスタックを使わず毎回確保するだけで、結果は同じ。確保が増えることは、変異テストの対象外の `AllocationTest` が検出する |
| `KTypeTreeSetConversions.kt` | `addAll` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 2 | コンパイラが生成する `step > 0` を `>= 0` に、`step < 0` を `<= 0` に(51 行) | `KTypeListConversions.kt` と同じ。プログレッションの `step` は 0 にならないので等価 |
| `TreeSupport.kt` | `treeBalance` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 2 | `right > 3 * left` と `left > 3 * right` を `>=` に(`TreeSupport.kt` の 59 行) | 重みがちょうど 3 倍のときにも回転する。回転後も重みの比は 3 倍以内に収まるので、木の形が変わるだけで平衡は保たれる。左右は対称で、片方は `TIMED_OUT` だった |
| `KTypeVTypeHashMap.kt` | `insertAt`、`removeAt`、`rehash`、`clear` | `MathMutator` | `Replaced integer addition with subtraction` | 1 | `modCount++` を `modCount--` に(143、230、272、287 行) | `KTypeHashSet.kt` と同じく、`modCount` は変化の有無だけを比較するので等価 |
| `KTypeVTypeHashMap.kt` | `putAll` | `VoidMethodCallMutator` | `removed call to ac_primitive_collections/KTypeVTypeHashMap::ensureCapacity` | 1 | `putAll(other)` の事前の拡張を消す(292 行) | 続く `set` が必要な分だけ拡張する。変わるのは拡張の回数だけ |
| `KTypeVTypeTreeMap.kt` | `insert`、`removeNode`、`clear` | `MathMutator` | `Replaced integer addition with subtraction` | 1 | `modCount++` を `modCount--` に(245、393、406 行) | `KTypeTreeSet.kt` と同じく、`modCount` は変化の有無だけを比較するので等価 |
| `KTypeVTypeTreeMap.kt` | `findNode`、`descend` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `key < x` を `<=` に(84、228 行) | 等しいときは直前の `==` の判定で抜けているので、ここには来ない |
| `KTypeVTypeTreeMap.kt` | `newNode` | `MathMutator` | `Replaced long addition with subtraction` | 1 | `node + 1L` を `node - 1L` に(254 行) | `KTypeTreeSet.kt` の `newNode` と同じ理由で結果が同じ |
| `KTypeVTypeTreeMap.kt` | `removeKth` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `i < before` を `<=` に(533 行) | 等しいときは直前の `i == before` の判定で抜けているので、ここには来ない |
| `KTypeVTypeTreeMap.kt` | `takeStack` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `spare.size < path.size` を `<=` に(565 行) | `KTypeTreeSet.kt` の `takeStack` と同じ。毎回確保するだけで結果は同じ。確保が増えることは `AllocationTest` が検出する |
| `KTypeTreeMultiset.kt` | `add`、`removeOneAt`、`removeNode`、`clear` | `MathMutator` | `Replaced integer addition with subtraction` | 1 | `modCount++` を `modCount--` に(230、290、322、335 行) | `KTypeTreeSet.kt` と同じく、`modCount` は変化の有無だけを比較するので等価 |
| `KTypeTreeMultiset.kt` | `contains`、`descend` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `value < key` を `<=` に(142、174 行) | 等しいときは直前の `==` の判定で抜けているので、ここには来ない |
| `KTypeTreeMultiset.kt` | `add` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `value < keys[parent]` を `<=` に(225 行) | 値がないときだけ来るので、親のキーと等しくなることはない |
| `KTypeTreeMultiset.kt` | `newNode` | `MathMutator` | `Replaced long addition with subtraction` | 1 | `node + 1L` を `node - 1L` に(248 行) | `KTypeTreeSet.kt` の `newNode` と同じ理由で結果が同じ |
| `KTypeTreeMultiset.kt` | `takeStack` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `spare.size < path.size` を `<=` に(477 行) | `KTypeTreeSet.kt` の `takeStack` と同じ。毎回確保するだけで結果は同じ。確保が増えることは `AllocationTest` が検出する |
| `KTypeTreeMultiset.kt` | `hashCode` | `MathMutator` | `Replaced integer addition with subtraction` | 2 | 値のハッシュか個数を、足す代わりに引く(682 行) | ハッシュの値そのものは約束していない。変異後も値と個数から決まるので、等しい多重集合のハッシュは等しい |
| `FixedBitSet.kt` | `shlAssign`、`shrAssign`、`orShiftLeft` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `distance >= size` を `>` に(`FixedBitSet.kt` の 147、165、183 行) | `distance == size` のときは、打ち切らなくても全ビットが範囲の外へ出る。長さの内側に残るビットはなく、余りのビットは `clearTail` が消すので、結果が同じ |
| `FixedBitSet.kt` | `hashCode` | `MathMutator` | `Replaced integer addition with subtraction` | 1 | 長さとビットのハッシュを、足す代わりに引く(386 行) | ハッシュの値そのものは約束していない。変異後も長さとビットから決まるので、等しいビット列のハッシュは等しい |
| `FastSet.kt` | `atLeast` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `value >= limit` を `>` に(`FastSet.kt` の 186 行) | `value == limit` のときは、打ち切らなくても、`limit` 以上のビットがどの段でも 0 なので見つからず、同じ -1 になる |
| `FastSet.kt` | `below` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 1 | `value <= 0` を `<` に(216 行) | `value == 0` のときは `atMost(-1)` になり、同じ -1 を返す |
| `FastSet.kt` | `hashCode` | `MathMutator` | `Replaced integer addition with subtraction` | 1 | 上限と要素のハッシュを、足す代わりに引く(328 行) | `FixedBitSet.kt` の `hashCode` と同じ理由で、等しい集合のハッシュは等しい |
| `CsrGraph.kt` | `addEdge` | `MathMutator` | `Replaced long addition with subtraction` | 1 | `n + 1L` を `n - 1L` に(106 行) | `KTypeList.kt` の `add` と同じ。満杯のときだけ呼ばれ、`nextCapacity` は最低でも 1.5 倍(下限 8)を返すので結果が同じ |
| `KTypeTreeMultisetConversions.kt` | `addAll` | `ConditionalsBoundaryMutator` | `changed conditional boundary` | 2 | コンパイラが生成する `step > 0` を `>= 0` に、`step < 0` を `<= 0` に(48 行) | `KTypeListConversions.kt` と同じ。プログレッションの `step` は 0 にならないので等価 |
