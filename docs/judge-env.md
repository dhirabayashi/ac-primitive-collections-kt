# ジャッジ環境の実測記録

## 1. AtCoder コードテスト(`e2e/judge-probe/Main.kt`)

計測日: 2026-11-05。1 回の実行結果です。

コードテストと本番のジャッジが同じマシン構成かは確認していません。

### 環境

| 項目 | 値 |
|---|---|
| Kotlin / Java | 2.2.10 / 23.0.2 |
| OS / アーキテクチャ | Linux / amd64 |
| CPU | Intel Xeon Platinum 8488C(AVX、AVX2、AVX-512F、AVX-512DQ、BMI2) |
| `UseAVX` | 3(AVX-512 まで有効) |
| プロセッサ数 | **1** |
| GC | **Serial**(`Copy`、`MarkSweepCompact`) |
| `MaxHeapSize` | 1000341504 バイト(954 MiB) |
| `maxMemory()` | **922 MiB** |
| `InitialHeapSize` | 62914560 バイト(60 MiB) |
| 物理メモリ | 3905688 kB(`MemTotal`) |
| JVM 引数 | `-Xss1024M -DONLINE_JUDGE=true` |
| `CICompilerCount` | 2 |
| `DontCompileHugeMethods` | true |
| cgroup の上限 | 取得できず |

`MaxHeapSize` は物理メモリの約 1/4 で、JVM の既定値と一致します。

### ソート時間(ランダムデータ)

`first` は 1 回目、`min` は複数回の最小値です(200,000 要素は 5 回、5,000,000 要素は 3 回)。5,000,000 要素は 200,000 要素の後に実行しているので、`first` はコールドスタートの値ではありません。

| 対象 | 200,000 要素 first / min | 5,000,000 要素 first / min |
|---|---|---|
| `IntArray`、`Arrays.sort` | 51 / 5 ms | 170 / 37 ms |
| `LongArray`、`Arrays.sort` | 53 / 4 ms | 78 / 74 ms |
| `LongArray`、8 bit 基数ソート | 62 / 5 ms | 167 / 167 ms |
| `DoubleArray`、`Arrays.sort` | 60 / 4 ms | 112 / 76 ms |

### 生ログ

```
kotlin=2.2.10 java=23.0.2 vm=OpenJDK 64-Bit Server VM
os=Linux arch=amd64
args=[-Xss1024M, -DONLINE_JUDGE=true]
processors=1 maxMemoryMiB=922
gc=[Copy, MarkSweepCompact]
vm.UseAVX=3
vm.UseSSE=4
vm.MaxHeapSize=1000341504
vm.InitialHeapSize=62914560
vm.ThreadStackSize=1048576
vm.CICompilerCount=2
vm.TieredCompilation=true
vm.DontCompileHugeMethods=true
cpu=Intel(R) Xeon(R) Platinum 8488C
cpuFlags=[avx, avx2, avx512f, avx512dq, bmi2]
memTotal=MemTotal:        3905688 kB
cgroupMemoryMax=null
cgroupCpuMax=null
sort label=int-Arrays.sort n=200000 firstMs=51 minMs=5
sort label=long-Arrays.sort n=200000 firstMs=53 minMs=4
sort label=long-radix8 n=200000 firstMs=62 minMs=5
sort label=double-Arrays.sort n=200000 firstMs=60 minMs=4
sort label=int-Arrays.sort n=5000000 firstMs=170 minMs=37
sort label=long-Arrays.sort n=5000000 firstMs=78 minMs=74
sort label=long-radix8 n=5000000 firstMs=167 minMs=167
sort label=double-Arrays.sort n=5000000 firstMs=112 minMs=76
```

## 2. ヒープ上限の再現実験(ローカル)

コードテストの値に合わせて、ローカルの JDK 23(arm64)で計測しました。

```
-XX:+UseSerialGC -XX:MaxHeapSize=1000341504 -XX:InitialHeapSize=62914560 -XX:ActiveProcessorCount=1 -Xss1024M
```

`maxMemory()` はローカルで 928 MiB、コードテストで 922 MiB と少し異なるので、以下は目安です。

| 計測 | 結果 |
|---|---|
| 1 個の配列として確保できる最大サイズ(Int、Long とも) | 約 637 MiB |
| `IntArray` を 2 倍ずつ拡張 | 271 MiB(約 7100 万要素)まで。543 MiB への拡張で失敗 |
| `IntArray` を 1.5 倍ずつ拡張 | 331 MiB(約 8700 万要素)まで。497 MiB への拡張で失敗 |
| `IntArray` を 1.25 倍ずつ拡張 | 345 MiB(約 9000 万要素)まで。431 MiB への拡張で失敗 |

## 3. コンパイル時間の参考値(ローカル)

Apple M1、1 プロセッサ、ヒープ 512 MB で、単純なクラスを繰り返した合成コードをコンパイルした値です。別のエージェントによる検証時の計測で、再現は確認していません。ジャッジの値ではないので、増え方の目安にとどめます。

| ソースサイズ | コンパイル時間 |
|---|---|
| 最小(`main` のみ) | 2.5 秒 |
| 32 KiB | 4.8 秒 |
| 128 KiB | 7.4 秒 |
| 512 KiB | 13.9 秒 |

## 4. ジャッジ再現環境(Docker、arm64 上の x64 エミュレーション)

計測日: 2026-11-06。`--cpus=1 --memory=3900m` で実行しました。`--cpus` を指定しないと、JVM は 8 プロセッサと G1 を選びます。**時間は Apple Silicon 上のエミュレーションの値で、ジャッジの値ではありません。** 増え方の目安にとどめます。

| 対象 | ソースサイズ | コンパイル時間 |
|---|---|---|
| `abc231c`(jar 方式) | 584 バイト | 11 秒 |
| `abc231c`(貼り付け) | 26.6 KB | 22〜26 秒 |
| `intlist-all`(jar 方式) | 4.4 KB | 16〜18 秒 |
| `intlist-all`(貼り付け) | 42.9 KB | 29 秒 |
| `size-probe.py` の出力 | 約 74 KB | 32 秒 |
| 同上 | 約 285 KB | 51 秒 |
| 同上 | 約 544 KB | 70 秒 |

`IntList` を 1 つ貼るだけでコンパイル時間が約 2 倍になりました。実機での上限の確認が必要です。

## 5. JMH(ローカル arm64、Serial GC、1 プロセッサ)

計測日: 2026-11-06。回帰の検知と傾向の確認用で、判断の根拠にはしません(計画書 §7.6)。

| `add`(ops/ms) | n = 1000 | n = 10^6 |
|---|---|---|
| `IntList` | 757 | 0.395 |
| `modCount` なしの比較クラス | 837 | 0.554 |
| `modCount` ありの比較クラス(先頭で加算) | 388 | 0.680 |
| `ArrayList<Int>` | 429 | 0.254 |

## 6. `IntList` と `ArrayList<Int>` の比較(AtCoder コードテスト)

計測日: 2026-11-06。`e2e/experiments/compare-arraylist/Main.kt`、10^6 要素、各 3 回。1 回ごとに別の JVM です。処理は追加、ランダムアクセス、全要素の走査、ソート、二分探索で、値は乱数です。両者の計算結果は一致しました。

| 指標 | `IntList` | `ArrayList<Int>` | 平均の比 |
|---|---|---|---|
| 処理時間 `ms`(JVM の起動を除く) | 290、366、356 | 754、889、828 | 2.4 倍速い |
| 実行時間(ms) | 414、463、460 | 854、984、914 | 2.1 倍速い |
| メモリ(KiB) | 57204、56956、57120 | 85564、85604、85280 | 0.67 倍 |

メモリは JVM 自体の分を含むプロセス全体の値です。この JVM の基礎分は測っていないので、「`java.util` 比で 1/3 以下」(計画書 §7.6)を満たすかは、この値では判断できません。

## 7. `LongIntMinHeap`(AtCoder)

ABC 340 D を 4 分ヒープの貼り付け形式(`e2e/usage/abc340d/Main.kt` をバンドルしたもの)で提出して AC、239 ms、48548 KiB(2026-11-06、未公開状態のコードで、終了済みコンテストへの提出)。

コードテストでの比較は次のとおりです。計測日: 2026-11-06。`e2e/experiments/compare-priorityqueue/Main.kt`、20 万頂点、100 万辺の Dijkstra、各 3 回。1 回ごとに別の JVM です。3 種類の計算結果は一致しました。

| 指標 | `LongIntMinHeap`(4 分) | 2 分ヒープ | `PriorityQueue<Pair<Long, Int>>` |
|---|---|---|---|
| 処理時間 `ms`(グラフの構築と JVM の起動を除く) | 105、94、95 | 113、102、95 | 231、243、212 |
| 実行時間(ms) | 268、292、301 | 274、269、259 | 395、415、375 |
| メモリ(KiB) | 83988、84060、83504 | 84048、83852、83668 | 88040、89296、87820 |

- **`PriorityQueue` との比較:** 平均で、処理時間は 2.3 倍速く、実行時間は 1.4 倍速いです。実行時間の差が小さいのは、どの種類にも同じくらいかかる JVM の起動とグラフの構築(約 170〜190 ms)を含むためです。メモリは 0.95 倍ですが、JVM とグラフの分を含むプロセス全体の値なので、ヒープ自体の差は分かりません。
- **`modCount` の影響:** 上の表は `modCount` を入れる前の値です。下の「`modCount` を入れた後の確認」で測り直し、悪化は見られませんでした。
- **4 分と 2 分の比較:** 差を判別できません。処理時間は 4 分がやや短く(平均 98 と 103 ms)、実行時間は 2 分がやや短い(平均 287 と 267 ms)うえ、どちらもばらつきの範囲です。切り替える根拠がないので、4 分のままにします。

### `modCount` を入れた後の確認

計測日: 2026-11-07。コードは `0564108` を貼り付け形式にしたものです(未公開の状態で、コードテストと終了済みコンテストへの提出)。

| 確認 | 結果 |
|---|---|
| Dijkstra の処理時間 `ms`(`e2e/experiments/compare-priorityqueue/Main.kt`、`ours`、20 万頂点、100 万辺、各回別の JVM) | 93、87、103(平均 94)。入れる前は 105、94、95(平均 98)。結果の値も `370945172369353` で期待どおり |
| ABC 340 D の提出 | AC、269 ms。入れる前は 239 ms。どちらも 1 回ずつなので、この差が `modCount` によるものかは判別できない |
| `Max`、`Double`、`Obj` の動作(`e2e/usage/pair-heap-variants/Main.kt`、コードテスト) | 出力は `expected.txt` と一致 |

実行前に「処理時間の平均が 120 ms 以下なら問題なし」と決めており、これを満たしました。18 クラスのうち AtCoder で動かしたのは、`pair-heap-variants` の 6 クラスと `LongIntMinHeap` です。

## 8. 分かったこと

1. **Long / Double の自然順ソートは `Arrays.sort` を使います。** 5,000,000 要素の Long で `Arrays.sort` は基数ソートの 2 倍以上速く、採用条件を満たしません。ローカル(arm64)の結果とは逆でした。
2. **コールドスタートの影響が大きいです。** 200,000 要素の 1 回目は最小値の約 10 倍かかります。プロセッサが 1 個なので、JIT コンパイルと本体が同じ CPU を取り合います。1 回実行の時間を重視して計測します。
3. **使えるヒープは約 922 MiB です。** 問題のメモリ制限が大きくても、`-Xmx` がないので増えません(物理メモリが同じ場合)。
4. **配列の拡張は `maxMemory()` よりかなり手前で失敗します。** 新旧の配列が同時に必要で、1 個の配列も約 637 MiB までです。
5. **並列化の効果はありません。** Serial GC とプロセッサ 1 個の環境です。

## 9. argsort の比較(AtCoder コードテスト)

`e2e/experiments/compare-argsort/Main.kt` で、キーで添字を並べる方法を比べます(計画書 §6)。1 行目を `spawn` にすると、続く行をそれぞれ新しい JVM で実行します。そのため、1 回のコードテストで、提出と同じコールドスタートを何通りも測れます。

**候補**

| キー | 候補 |
|---|---|
| Int | 今の方式(キーと添字を Long に詰めて `Arrays.sort`)、添字のマージソート(`IntArray.sortWith`)、標準の `indices.sortedBy` |
| Long | 今の 8 bit LSD 基数ソート、16 bit LSD 基数ソート、ハイブリッド(キーの幅が 2^32 未満なら詰めて `Arrays.sort`、それ以外は 8 bit 基数ソート)、標準の `indices.sortedBy` |

添字のマージソートは、Long キーでは外しました。Docker のジャッジ再現環境(2026-12-12)で、8 bit 基数ソートより、8 通りの条件(20 万と 100 万要素、4 種類のキー)すべてで 1 回目も最小値も遅かったためです。どちらも純粋な Java のコードなので、エミュレーションでも比べられると判断しました。`Arrays.sort` を使う方式は、エミュレーションでは極端に遅いので(20 万要素の Int キーで 1 回目が 510〜682 ms)、Docker では外していません。

**採用の条件(計測前に決めた)**

判断には、20 万要素の 1 回目(`firstMs`)を使います。1 回の提出で呼ぶのは、ほとんどが 1 回だからです。

- **Long キー:** 全範囲(`full`)と 10^9 未満(`small`)の両方で、8 bit 基数ソートより 1.3 倍以上速く、重複が多いキー(`ties`)で遅くならない候補があれば、そのうち最も速いものに替えます。なければ 8 bit 基数ソートのままにします。
- **Int キー:** 添字のマージソートが `full` と `ties` の両方で 1.3 倍以上速い場合だけ替えます。そうでなければ今の方式のままにします。
- **標準との比較:** 採用した方式と標準の `sortedBy` の比を、Phase 2 の完了条件の「`java.util` 比の性能」として記録します。

**結果**

計測日: 2026-12-12。コードテストで 1 回実行しました(`spawn`、20 万要素、各ワークロード 3 回、ライブラリは `9b18f5c` と同じ)。終了コード 0、実行時間 5825 ms、メモリ 116760 KiB。各方式の `check` は、同じキーと n で一致しました。`processMs` は子の JVM の起動を含みます。

| 方式 | `full` first / min | `small` first / min | `ties` first / min |
|---|---|---|---|
| Int、今の方式(詰めて `Arrays.sort`) | 81 / 11 | | 87 / 26 |
| Int、添字のマージソート | 75 / 41 | | 52 / 37 |
| Int、標準の `sortedBy` | 172 / 55 | | 120 / 55 |
| Long、8 bit 基数ソート(今の方式) | 49 / 14 | 43 / 12 | 36 / 11 |
| Long、16 bit 基数ソート | 59 / 11 | 40 / 8 | 27 / 7 |
| Long、ハイブリッド | 77 / 13 | 79 / 26 | 60 / 20 |
| Long、標準の `sortedBy` | 173 / 61 | 180 / 52 | 120 / 61 |

100 万要素の `full` は、8 bit 基数ソートが 112 / 48 ms、16 bit 基数ソートが 95 / 55 ms でした(判断には使わない)。

**判断**

- **Long キーは 8 bit 基数ソートのままにします。** 1 回目の比(8 bit 基数ソート ÷ 候補)は、16 bit 基数ソートが `full` 0.83、`small` 1.07、`ties` 1.33 で、ハイブリッドが 0.64、0.54、0.60 でした。どちらも、`full` と `small` の両方で 1.3 倍以上という条件を満たしません。ハイブリッドは、キーの幅が狭くても、詰めて `Arrays.sort` する方が基数ソートより遅くなりました。
- **Int キーは今の方式のままにします。** 添字のマージソートの比は `full` 1.08、`ties` 1.67 で、`full` が条件を満たしません。
- **標準との比較:** 1 回目で、Int キーは標準の `sortedBy` より `full` で 2.12 倍、`ties` で 1.38 倍速く、Long キーは `full` で 3.53 倍、`small` で 4.19 倍、`ties` で 3.33 倍速いです。

**計測後に気づいたこと(判断には使っていない)**

`ties` のキーは Int と Long で同じ値です(`check` が一致)。その 1 回目は、Int の今の方式が 87 ms、Long の 8 bit 基数ソートが 36 ms で、2.42 倍の差がありました。1 回目に限れば、Int キーでも基数ソートの方が速い可能性があります。最小値は 26 と 11 ms です。ただし、`ties` は 0〜99 なので、基数ソートは上位 7 バイトのパスを飛ばし、1 パスで終わります。基数ソートに有利な条件です。この比較は計測前に決めた条件に入っておらず、全範囲の Int キーでは基数ソートを測っていません(`full` のキーは Int と Long で違う値)。そのため、ここでは替えません。確かめる場合は、計画書の「積んである作業」に置いた手順で、改めて条件を決めてから測ります。

## 10. argsort の代表問題(AtCoder)

ABC 113 C を、`e2e/usage/abc113c/Main.kt` の貼り付け形式で提出し、AC、333 ms、66464 KiB でした(2026-12-12、ライブラリは `9b18f5c` と同じで、終了済みのコンテストへの提出)。(県, 年) を 1 つの Long のキーにして `LongArray.argsort()` を呼ぶので、Long キーの経路(8 bit 基数ソート)を通ります。M は最大 10^5 です。提出前に Docker のジャッジ再現環境で、サンプルと、最大サイズのランダムな入力(Python の参照解と照合)の出力が正しいことを確かめました。
