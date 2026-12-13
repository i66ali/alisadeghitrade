# Ali Sadeghi Trading Pro v0.8

Android market chart/watchlist with expanded public-source coverage, local chart indicators, drawing tools, and simple price alerts.

## v0.6 changes
- Expanded Forex coverage using Yahoo Finance chart symbols such as `EURUSD=X`. These are public, unofficial endpoints and may be delayed, blocked, or throttled.
- Expanded crypto symbols using Binance public klines/WebSocket with Coinbase Exchange public endpoints as a fallback where a Coinbase product exists.
- Gold chart uses Yahoo Finance `GC=F` (COMEX gold futures proxy), not a guaranteed spot XAU/USD broker feed. Silver uses `SI=F`.
- Added common stocks and indices using Yahoo Finance's unofficial chart endpoint.
- Added selectable EMA 20, EMA 50, SMA 20, and Bollinger Bands overlays.
- Added horizontal price levels and two-tap trendline drawing on the chart, with a clear drawings control.
- Added saved price alerts for crossing above/below a target. Alerts are evaluated while the instrument's chart is open; this version does not provide background push/notification delivery.
- Kept Pine Script source editor, local save, starter template, and share action.
- Java and Kotlin JVM targets remain aligned to Java 17; GitHub Actions uploads the v0.7 APK artifact.

## Public data coverage and limitations
| Asset class | Source | Data | Important limitation |
|---|---|---|---|
| Crypto | Binance public REST/WebSocket; Coinbase Exchange fallback | Trade prices and OHLC candles | Public endpoints may be regionally blocked, rate-limited, or change. Not every asset is listed on both exchanges. |
| Forex | Yahoo Finance chart endpoint (`PAIR=X`) | Indicative quotes and historical bars | Unofficial endpoint; not a broker quote, spread, or guaranteed real-time feed. Some pairs/timeframes may not be available. |
| Gold/Silver | Yahoo Finance futures (`GC=F`, `SI=F`) | Indicative futures quote and history | Futures proxy, not spot XAU/USD or broker pricing. |
| Stocks/indices | Yahoo Finance chart endpoint | Indicative quotes and historical bars | Unofficial endpoint; exchange delays, market hours, and throttling apply. |

No free source guarantees unrestricted real-time OHLC for every market, especially OTC forex and spot gold. When a source does not provide a symbol/timeframe, the app reports that source error instead of fabricating candles. Data is for display/education and must not be treated as executable broker prices.

## Chart tools
- EMA 20, EMA 50, SMA 20, Bollinger Bands (20, 2 standard deviations).
- Horizontal line: select `Horizontal`, then tap the chart to place a price level.
- Trendline: select `Trendline`, then tap two points to draw a segment. Tap two more points for another segment.
- Clear removes the drawings from the current chart session.
- Price alerts: tap the bell, enter a price and choose above/below. Alert evaluation runs only while that chart is open in the foreground.

## Pine Editor
The editor supports source editing, local save, template restore, and sharing. It does not include TradingView's proprietary Pine compiler/runtime, Strategy Tester, or TradingView alert engine. Compile and test Pine scripts on TradingView.

## Build APK with GitHub Actions
1. Put the extracted project contents at the root of the repository (not the ZIP file itself).
2. Push to `main`, or use **Actions → Build Android APK → Run workflow**.
3. Download `AliSadeghiTradingPro-v0.8-debug-apk` from the successful workflow's Artifacts.

Build requirements: JDK 17, Android SDK, Gradle 8.9.

## Security and privacy
The Android app connects directly to public endpoints and does not require a private LAN IP, user API key, or personal backend. No trades are placed by this app.


## v0.8 chart price scale
- Added a right-side price scale with six labeled price levels.
- Added a highlighted live/current-price marker and dashed horizontal price line.
- The chart range expands to include the latest live quote, with a small visual margin.
- Price precision is selected for common forex pairs, JPY pairs, gold, silver, crypto, and stocks.

## v0.7 Pine indicator alerts

The Pine Editor can save and apply a supported Pine-like indicator subset to the chart. Supported features include `indicator()`, `input.int/float`, OHLCV series, `ta.ema`, `ta.sma`, `ta.rsi`, `ta.crossover`, `ta.crossunder`, `plot(variable)`, and `alertcondition()`. Plots are overlaid on the candlestick chart. Alert conditions are evaluated on the latest available candle and shown in-app while the relevant chart is open.

This is not TradingView's proprietary Pine Script compiler or full runtime. Many Pine language features, built-ins, drawing objects, strategies, and TradingView push alerts are not supported. Use TradingView to validate full Pine scripts.


## Gold Daily integration
- Added a dedicated **Gold Daily** tab to the Android app.
- Reads the same endpoint used by the supplied Gold Daily project: `https://tools.daneshjooyar.com/api/v1/currencies`.
- Displays gold, currency, and cryptocurrency price lists, source name, and API last-update value.
- Supports category filtering and manual refresh; it also refreshes every five minutes while the screen's process is active.
- Gold Daily prices are shown in Rial as returned by that API.
- This endpoint supplies quote/list data only. It does not provide OHLC history, bid/ask spreads, or a tick WebSocket. Existing chart candles and chart live-feed logic are therefore preserved and continue using their current sources.
