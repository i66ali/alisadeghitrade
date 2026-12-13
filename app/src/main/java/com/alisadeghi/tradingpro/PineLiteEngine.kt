package com.alisadeghi.tradingpro

/**
 * Safe, deliberately limited Pine-compatible evaluator. It is NOT TradingView's Pine runtime.
 * Supports indicator(), assignments, input.int/float, ta.ema/sma/rsi/crossover/crossunder,
 * OHLCV series, plot(), and alertcondition() with simple comparisons and and/or.
 */
data class PinePlot(val title: String, val values: List<Double>)
data class PineSignal(val title: String, val message: String, val fired: Boolean)
data class PineEvaluation(val plots: List<PinePlot>, val signals: List<PineSignal>, val errors: List<String>)

object PineLiteEngine {
    private data class AlertRule(val condition: String, val title: String, val message: String)

    fun evaluate(source: String, candles: List<OhlcCandle>): PineEvaluation {
        if (candles.isEmpty()) return PineEvaluation(emptyList(), emptyList(), listOf("No candle data"))
        val errors = mutableListOf<String>()
        val series = mutableMapOf<String, List<Double>>()
        series["open"] = candles.map { it.open }; series["high"] = candles.map { it.high }
        series["low"] = candles.map { it.low }; series["close"] = candles.map { it.close }
        series["volume"] = candles.map { it.volume }
        val plots = mutableListOf<PinePlot>()
        val rules = mutableListOf<AlertRule>()
        val lines = source.lines().map { it.substringBefore("//").trim() }.filter { it.isNotBlank() }
        val inputPattern = Regex("input\\.(?:int|float)\\(\\s*(-?[0-9]+(?:\\.[0-9]+)?)")
        val assignment = Regex("^([A-Za-z_][A-Za-z0-9_]*)\\s*=\\s*(.+)$")
        val plotPattern = Regex("^plot\\(\\s*([A-Za-z_][A-Za-z0-9_]*)\\s*(?:,.*)?\\)$")
        val alertPattern = Regex("^alertcondition\\(\\s*(.+?)\\s*,\\s*title\\s*=\\s*\"([^\"]*)\"\\s*,\\s*message\\s*=\\s*\"([^\"]*)\"\\s*\\)$")
        for (line in lines) {
            if (line.startsWith("//@") || line.startsWith("indicator(") || line.startsWith("strategy(") || line.startsWith("study(") || line.startsWith("//")) continue
            val ar = alertPattern.find(line)
            if (ar != null) { rules += AlertRule(ar.groupValues[1], ar.groupValues[2], ar.groupValues[3]); continue }
            val pr = plotPattern.find(line)
            if (pr != null) { series[pr.groupValues[1]]?.let { plots += PinePlot(pr.groupValues[1], it) }; continue }
            val m = assignment.find(line)
            if (m != null) {
                val name = m.groupValues[1]; val expr = m.groupValues[2]
                val input = inputPattern.find(expr)
                if (input != null) { series[name] = List(candles.size) { input.groupValues[1].toDouble() }; continue }
                val computed = computeSeries(expr, candles, series)
                if (computed != null) series[name] = computed else if (!expr.startsWith("color.") && !expr.startsWith("shape.")) errors += "Unsupported expression: $line"
                continue
            }
            if (line.startsWith("plot(")) errors += "Only plot(variable) is supported: $line"
        }
        val signals = rules.map { rule ->
            val fired = evalCondition(rule.condition, candles.lastIndex, candles, series)
            PineSignal(rule.title, rule.message, fired)
        }
        return PineEvaluation(plots, signals, errors.distinct())
    }

    private fun computeSeries(expr: String, candles: List<OhlcCandle>, vars: Map<String, List<Double>>): List<Double>? {
        val fn = Regex("^ta\\.(ema|sma|rsi)\\(\\s*([A-Za-z_][A-Za-z0-9_]*)\\s*,\\s*([A-Za-z_][A-Za-z0-9_]*|\\d+)\\s*\\)$").find(expr)
        if (fn != null) {
            val src = vars[fn.groupValues[2]] ?: return null
            val n = (vars[fn.groupValues[3]]?.lastOrNull()?.toInt() ?: fn.groupValues[3].toIntOrNull() ?: return null).coerceIn(1, 500)
            return when (fn.groupValues[1]) {
                "sma" -> src.indices.map { i -> if (i + 1 < n) Double.NaN else src.subList(i-n+1, i+1).average() }
                "ema" -> { val out = MutableList(src.size) { Double.NaN }; val alpha=2.0/(n+1.0); var e=Double.NaN
                    src.forEachIndexed { i, v -> if (i == n-1) e=src.take(n).average() else if (i >= n) e=v*alpha+e*(1-alpha); if (i>=n-1) out[i]=e }; out }
                else -> { val out=MutableList(src.size){Double.NaN}; for(i in n until src.size){ val changes=(i-n+1..i).map{src[it]-src[it-1]}; val gain=changes.filter{it>0}.sum()/n; val loss= -changes.filter{it<0}.sum()/n; out[i]=if(loss==0.0)100.0 else 100.0-100.0/(1.0+gain/loss) }; out }
            }
        }
        if (vars.containsKey(expr)) return vars[expr]
        return expr.toDoubleOrNull()?.let { v -> List(candles.size) { v } }
    }

    private fun evalCondition(raw: String, i: Int, candles: List<OhlcCandle>, vars: Map<String, List<Double>>): Boolean {
        val expr = raw.trim().removeSurrounding("(", ")").trim()
        splitLogical(expr, " or ")?.let { return evalCondition(it.first, i, candles, vars) || evalCondition(it.second, i, candles, vars) }
        splitLogical(expr, " and ")?.let { return evalCondition(it.first, i, candles, vars) && evalCondition(it.second, i, candles, vars) }
        val cross = Regex("^ta\\.(crossover|crossunder)\\(\\s*([A-Za-z_][A-Za-z0-9_]*)\\s*,\\s*([A-Za-z_][A-Za-z0-9_]*)\\s*\\)$").find(expr)
        if (cross != null && i > 0) {
            val a=vars[cross.groupValues[2]] ?: return false; val b=vars[cross.groupValues[3]] ?: return false
            if (i>=a.size || i>=b.size) return false
            return if(cross.groupValues[1]=="crossover") a[i]>b[i] && a[i-1]<=b[i-1] else a[i]<b[i] && a[i-1]>=b[i-1]
        }
        if (expr == "true") return true
        if (expr == "false") return false
        val op = listOf(">=", "<=", "==", "!=", ">", "<").firstOrNull { token -> expr.contains(token) } ?: return false
        val parts=expr.split(op, limit=2); if(parts.size!=2) return false
        val a=value(parts[0].trim(),i,vars); val b=value(parts[1].trim(),i,vars)
        return when(op){">"->a>b;"<"->a<b;">="->a>=b;"<="->a<=b;"=="->a==b;else->a!=b}
    }
    private fun splitLogical(s:String, op:String): Pair<String,String>? {
        val idx=s.indexOf(op); if(idx<0) return null
        return s.substring(0,idx).trim() to s.substring(idx+op.length).trim()
    }
    private fun value(token:String,i:Int,vars:Map<String,List<Double>>):Double {
        token.toDoubleOrNull()?.let{return it}
        val hist=Regex("^([A-Za-z_][A-Za-z0-9_]*)\\[(\\d+)\\]$").find(token)
        if(hist!=null){val a=vars[hist.groupValues[1]]?:return Double.NaN; val at=i-hist.groupValues[2].toInt();return a.getOrNull(at)?:Double.NaN}
        return vars[token]?.getOrNull(i) ?: Double.NaN
    }
}
