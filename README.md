# My Toilet Sound（トイレの音消し）

川のせせらぎを 30 秒間再生して、トイレまわりの音を気になりにくくする Android アプリです。
旧版（`MyToiletSound`）を、Kotlin + Jetpack Compose のネイティブアプリとして書き直したものです。

## 主な機能

- **開始 / 停止**: 「開始」を押すと川の音が 30 秒間流れます。残り時間はリングとカウントダウンで表示され、最後の 1.5 秒はフェードアウトしながら自動停止します。「停止」でいつでも即停止できます。
- **2 言語対応（日本語 / 英語）**: 端末の言語設定に追従します。Android 13 以降では、システム設定の「アプリごとの言語」からも切り替えられます（`values/strings.xml` = 英語、`values-ja/strings.xml` = 日本語）。
- **About 画面**: 右上の情報アイコンから、バージョン・作者メール・効果音のクレジット・Google Play へのリンクを表示します。
- **バックグラウンドでは再生しない**: 旧アプリと同じく、ホームに戻るなどアプリがバックグラウンドへ移ると再生を停止します。画面回転時は再生を継続します。
- **オーディオフォーカス対応**: 通話や他の音楽アプリの再生、イヤホンの取り外しなどで再生が中断された場合は、セッションを終了して待機状態に戻ります。
- **ダークテーマ / ライトテーマ**: 端末の外観モードに追従します（Material 3 のカラースキーム）。
- **横向きレイアウト**: 横向きではリングと操作系を左右に並べて表示します。
- **パーミッション不要**: 音声はアプリ内リソースとして同梱しているため、インターネット権限などの権限を一切要求しません。
- **広告なし**。

## 旧 Cordova 版との対応

| 旧 Cordova 版 | ネイティブ版 |
| --- | --- |
| `index.html` / `index_ja.html` をロケールで出し分け | `values/strings.xml`・`values-ja/strings.xml` によるリソース Localization + アプリごとの言語設定 (`localeConfig`) |
| Cordova Media プラグインで `river-4.mp3`（実データは約 60 秒）をそのまま再生 | Media3 ExoPlayer + `res/raw/river.mp3`。画面の説明どおり **30 秒で自動停止**（最後の 1.5 秒はフェードアウト） |
| 「再生中...」などのステータス表示 | 残り時間リング + カウントダウン + ステータステキスト（TalkBack 用のライブリージョン付き） |
| メニューボタン → About → `help.html` / `help_ja.html` | トップバーの情報アイコン → About 画面 |
| Version プラグインでバージョン表示 | `BuildConfig.VERSION_NAME`（`2.0.0`） |
| `pause` イベントで停止 | `MainActivity.onStop()`（画面回転時を除く）で停止 |
| Cordova のロボットスプラッシュ画像 | Android 12+ の SplashScreen API + 新しいアプリアイコン（旧アイコンをベクターで再現） |
| `INTERNET` / `ACCESS_NETWORK_STATE` 権限 | 権限なし |

その他:

- `applicationId` は旧アプリの `com.googlecode.my_cordova_examples.mytoiletsound` を維持しています（既存インストールからのアップデートを想定）。`versionCode` は前回リリースの 5 を飛ばして今回 6、`versionName` は 2.0.0 です。別の ID で配布したい場合は `app/build.gradle.kts` の `applicationId` を変更してください。
- ソースコードのパッケージ（namespace）は `com.naofum.toiletsound` です。
- `res/raw/river.mp3` は旧アプリの `assets/www/river-4.mp3` をそのまま同梱しています（ID3 タグのクレジット: SoundJay.com Sound Effects）。

## 技術スタック

- Kotlin 2.2.10（AGP 9 の組み込み Kotlin）
- Jetpack Compose（Compose BOM 2026.12.00）+ Material 3
- Media3 ExoPlayer 1.11.1
- AndroidX Core KTX / Core SplashScreen / Lifecycle / Activity Compose
- Gradle 9.8.2（Wrapper）+ Android Gradle Plugin 9.5.3
- `compileSdk` 37.2（マイナー API レベル指定）、`targetSdk` 37（Android 17）、`minSdk` 26（Android 8.0 以上）
- 単体テスト: JUnit 4 + kotlinx-coroutines-test
- UI テスト: Compose UI Test（`androidx.compose.ui.test.junit4.v2`）

## プロジェクト構成

```
.
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/naofum/toiletsound/
│       │   │   ├── MainActivity.kt            # エントリポイント（Splash / edge-to-edge / onStop で停止）
│       │   │   ├── audio/
│       │   │   │   ├── SoundPlayer.kt          # 再生の抽象インターフェース
│       │   │   │   └── ExoRiverSoundPlayer.kt  # Media3 ExoPlayer 実装（オーディオフォーカス等）
│       │   │   └── ui/
│       │   │       ├── MainViewModel.kt        # 30 秒セッション・フェードアウト・状態管理
│       │   │       ├── MainScreen.kt           # メイン画面（縦 / 横レイアウト）
│       │   │       ├── SoundRing.kt            # 残り時間リング・カウントダウン・波紋
│       │   │       ├── AboutScreen.kt          # About 画面
│       │   │       ├── ToiletSoundApp.kt       # メイン / About の画面遷移
│       │   │       ├── Previews.kt             # Android Studio プレビュー
│       │   │       └── theme/                  # Material 3 テーマ（Color / Theme / Type）
│       │   └── res/
│       │       ├── raw/river.mp3
│       │       ├── drawable/                   # ロゴ、起動アイコン、波、停止アイコン（すべてベクター）
│       │       ├── mipmap-anydpi-v26/            # アダプティブアイコン（テーマアイコン対応）
│       │       ├── values/                     # 英語文字列・色・テーマ
│       │       ├── values-ja/                  # 日本語文字列
│       │       ├── values-night/               # ダークテーマ用の背景色
│       │       └── xml/locales_config.xml
│       ├── test/…/MainViewModelTest.kt         # 単体テスト（16 件）
│       └── androidTest/…/MainActivityTest.kt   # Compose UI テスト（3 件）
├── gradle/libs.versions.toml                   # バージョンカタログ
├── build.gradle.kts / settings.gradle.kts / gradle.properties
└── README.md
```

## ビルド・実行

前提:

- JDK 17 以上（JDK 21 で動作確認済み）
- Android SDK: `platforms;android-37.2` と `build-tools;36.0.0` 以上
  - 未インストールの場合は `sdkmanager "platforms;android-37.2"` で追加できます。
- `ANDROID_HOME`（または `local.properties` の `sdk.dir`）が設定されていること

```bash
# デバッグ APK をビルド
./gradlew :app:assembleDebug

# 接続中の端末 / エミュレータへインストール
./gradlew :app:installDebug

# 単体テスト
./gradlew :app:testDebugUnitTest

# 実機 / エミュレータでの Compose UI テスト
./gradlew :app:connectedDebugAndroidTest

# Lint
./gradlew :app:lintDebug

# リリースビルド（R8 による難読化・リソース縮小あり。署名設定は別途必要）
./gradlew :app:assembleRelease
```

## 動作の仕組み（設計メモ）

- `MainViewModel` が再生セッションを管理します。`play()` で `SoundPlayer` を再生し、50ms 間隔のティッカーで経過時間を `StateFlow<MainUiState>` に反映します。経過 30 秒で自動的に `stop()` します。
- フェードアウトは最後の 1.5 秒で `SoundPlayer.setVolume(remaining / 1500)` を呼び出して線形に下げます。
- `SoundRing` の波紋アニメーションは Compose の無限アニメーションではなく、再生経過時間（`elapsedMillis`）から計算しています。そのため再生と完全に同期し、テスト時にも安定します。
- `SoundPlayer` をインターフェースにしているため、`MainViewModel` のロジックは実音声なしで単体テストできます（`MainViewModelTest` はフェイクの `SoundPlayer` と仮想クロックを使用）。
- `ExoRiverSoundPlayer` は Media3 ExoPlayer にオーディオフォーカス処理と `handleAudioBecomingNoisy` を任せ、割り込み（フォーカス喪失・イヤホン取り外し）やエラーを `SoundPlayer.Listener` 経由で ViewModel に通知します。
- UI テストは `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` を使用し、実際の `MainActivity` で開始 / 停止、About 画面の開閉を検証します。

## ライセンス・クレジット

- アプリのライセンス: Apache License 2.0（`LICENSE`）
- 効果音: SoundJay.com Sound Effects
- 作者: naofum（naofum@gmail.com）
