package com.zhiwei.agent.agent

import org.json.JSONObject

/**
 * 工具调用的入参契约校验层。
 *
 * 为什么要有这一层：以前模型给的参数错了，走的是同一条路——要么静默退化成空对象，
 * 要么被 catch 兜住变成一句「工具执行失败：xxx」。模型拿到的信息量几乎为零，
 * 只能反复用同样的参数重试，撞到上限为止。
 *
 * 这里把「参数为什么不对」翻译成模型能立刻修正的话：缺哪个字段、类型错了、枚举不支持。
 * 校验发生在真正执行之前，不合格就直接返回错误说明，不白跑一次 IO。
 */
object ToolArgs {

    sealed interface Result {
        /** 校验通过，可以执行 */
        data object Ok : Result

        /** 校验失败，[message] 会原样回到模型眼前 */
        data class Bad(val message: String) : Result
    }

    /**
     * 解析 + 校验一步到位。
     *
     * JSON 本身坏掉时不再静默吞掉——那是模型最容易犯也最容易改的错，
     * 直接告诉它「你给的 JSON 解析不了」比让它对着空对象猜好得多。
     */
    fun parse(raw: String): Pair<JSONObject?, Result> {
        val text = raw.trim()
        if (text.isEmpty()) return JSONObject() to Result.Ok
        return try {
            JSONObject(text) to Result.Ok
        } catch (e: Exception) {
            null to Result.Bad(
                "参数不是合法 JSON（${e.message}）。检查引号是否闭合、是否有多余逗号，然后重试。"
            )
        }
    }

    /** 必填字段检查：缺失时一次说全，别让模型补一个试一次 */
    fun require(args: JSONObject, vararg names: String): Result {
        val missing = names.filter { !args.has(it) || args.isNull(it) }
        if (missing.isEmpty()) return Result.Ok
        return Result.Bad("缺少必填参数：${missing.joinToString("、")}。补上再调用一次。")
    }

    /** 字符串字段：缺失或为空时给一句能直接照做的提示 */
    fun requireText(args: JSONObject, name: String, hint: String = ""): Result {
        val v = args.optString(name, "")
        if (v.isNotBlank()) return Result.Ok
        val tail = if (hint.isBlank()) "" else "（$hint）"
        return Result.Bad("参数 $name 不能为空$tail。")
    }

    /** 整数字段：模型常把数字写成字符串，这里兼容一下，实在转不了才报错 */
    fun requireInt(args: JSONObject, name: String): Result {
        if (!args.has(name)) return Result.Bad("缺少必填参数：$name（整数）。")
        return when (args.opt(name)) {
            is Int, is Long, is Double -> Result.Ok
            is String -> {
                val s = args.optString(name, "").trim()
                if (s.toIntOrNull() != null || s.toDoubleOrNull() != null) Result.Ok
                else Result.Bad("参数 $name 要整数，你给的是「$s」。")
            }
            else -> Result.Bad("参数 $name 要整数，实际类型不对。")
        }
    }

    /** 枚举字段：把可选值直接摆出来，省得模型猜 */
    fun oneOf(args: JSONObject, name: String, allowed: List<String>, default: String? = null): Result {
        if (!args.has(name) || args.optString(name).isBlank()) {
            return if (default != null) Result.Ok
            else Result.Bad("缺少参数 $name，可选：${allowed.joinToString(" / ")}。")
        }
        val v = args.optString(name)
        if (v in allowed) return Result.Ok
        return Result.Bad("参数 $name 不支持「$v」，可选：${allowed.joinToString(" / ")}。")
    }

    /** 路径类字段的顺手检查：空路径几乎总是模型漏填，提前拦住 */
    fun requirePath(args: JSONObject, name: String = "path"): Result {
        val v = args.optString(name, "")
        if (v.isNotBlank()) return Result.Ok
        return Result.Bad(
            "参数 $name 不能为空。要给具体路径（相对路径按工作区解析，例如 notes/a.md）。"
        )
    }
}