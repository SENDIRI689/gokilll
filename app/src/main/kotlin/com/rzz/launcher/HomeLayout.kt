package com.rzz.launcher

import org.json.JSONArray
import org.json.JSONObject

sealed class HomeItem {
    data class AppRef(val pkg: String) : HomeItem()
    data class Folder(val id: String, var name: String, val apps: MutableList<String> = mutableListOf()) : HomeItem()
}

/** Pure-Kotlin home layout model: pages of items, folders, JSON persistence. No Android dependencies except org.json. */
class HomeLayout(val capacity: Int = 24) {
    val pages: MutableList<MutableList<HomeItem>> = mutableListOf(mutableListOf())

    fun addPage(): Int { pages.add(mutableListOf()); return pages.lastIndex }

    fun removePage(i: Int): Boolean {
        if (pages.size <= 1 || i !in pages.indices || pages[i].isNotEmpty()) return false
        pages.removeAt(i); return true
    }

    fun contains(pkg: String) = pages.any { p -> p.any { it.holds(pkg) } }
    private fun HomeItem.holds(pkg: String) = when (this) {
        is HomeItem.AppRef -> this.pkg == pkg
        is HomeItem.Folder -> pkg in apps
    }

    fun place(pkg: String, page: Int, index: Int = Int.MAX_VALUE): Boolean {
        if (page !in pages.indices || pages[page].size >= capacity) return false
        remove(pkg)
        val list = pages[page]
        list.add(index.coerceIn(0, list.size), HomeItem.AppRef(pkg))
        return true
    }

    fun remove(pkg: String) {
        for (p in pages) {
            p.removeAll { it is HomeItem.AppRef && it.pkg == pkg }
            for (f in p.filterIsInstance<HomeItem.Folder>()) f.apps.remove(pkg)
            p.removeAll { it is HomeItem.Folder && it.apps.isEmpty() }
        }
    }

    fun moveApp(pkg: String, toPage: Int, index: Int = Int.MAX_VALUE): Boolean {
        if (toPage !in pages.indices || !contains(pkg)) return false
        val sameFull = pages[toPage].size >= capacity && pages[toPage].none { it is HomeItem.AppRef && it.pkg == pkg }
        return if (sameFull) false else place(pkg, toPage, index)
    }

    fun createFolder(a: String, b: String, name: String, id: String = java.util.UUID.randomUUID().toString()): HomeItem.Folder? {
        if (a == b) return null
        val page = pages.indexOfFirst { p -> p.any { it is HomeItem.AppRef && it.pkg == a } }
        if (page < 0 || !pages.any { p -> p.any { it is HomeItem.AppRef && it.pkg == b } }) return null
        val at = pages[page].indexOfFirst { it is HomeItem.AppRef && it.pkg == a }
        remove(a); remove(b)
        val f = HomeItem.Folder(id, name, mutableListOf(a, b))
        pages[page].add(at.coerceIn(0, pages[page].size), f)
        return f
    }

    fun folder(id: String) = pages.flatten().filterIsInstance<HomeItem.Folder>().firstOrNull { it.id == id }

    fun renameFolder(id: String, name: String): Boolean { val f = folder(id) ?: return false; f.name = name; return true }

    fun moveIntoFolder(pkg: String, id: String): Boolean {
        val f = folder(id) ?: return false
        if (pkg in f.apps) return true
        remove(pkg)
        val still = folder(id) ?: return false
        still.apps.add(pkg); return true
    }

    fun moveOutOfFolder(pkg: String, id: String, page: Int): Boolean {
        val f = folder(id) ?: return false
        if (pkg !in f.apps || page !in pages.indices || pages[page].size >= capacity) return false
        return place(pkg, page)
    }

    fun deleteFolder(id: String): Boolean {
        for (p in pages) {
            val i = p.indexOfFirst { it is HomeItem.Folder && it.id == id }
            if (i >= 0) {
                val f = p.removeAt(i) as HomeItem.Folder
                p.addAll(i.coerceAtMost(p.size), f.apps.map { HomeItem.AppRef(it) })
                return true
            }
        }
        return false
    }

    fun toJson(): String = JSONObject().put("version", 1).put("pages", JSONArray(pages.map { page ->
        JSONArray(page.map { item ->
            when (item) {
                is HomeItem.AppRef -> JSONObject().put("t", "app").put("pkg", item.pkg)
                is HomeItem.Folder -> JSONObject().put("t", "folder").put("id", item.id).put("name", item.name).put("apps", JSONArray(item.apps))
            }
        })
    })).toString()

    companion object {
        fun fromJson(s: String, capacity: Int = 24): Result<HomeLayout> = runCatching {
            val root = JSONObject(s)
            require(root.getInt("version") == 1) { "unsupported version" }
            val out = HomeLayout(capacity)
            out.pages.clear()
            val ps = root.getJSONArray("pages")
            for (i in 0 until ps.length()) {
                val arr = ps.getJSONArray(i)
                val page = mutableListOf<HomeItem>()
                for (j in 0 until arr.length()) {
                    val o = arr.getJSONObject(j)
                    page.add(when (o.getString("t")) {
                        "app" -> HomeItem.AppRef(o.getString("pkg"))
                        "folder" -> HomeItem.Folder(o.getString("id"), o.getString("name"),
                            o.getJSONArray("apps").let { a -> MutableList(a.length()) { k -> a.getString(k) } })
                        else -> error("bad item")
                    })
                }
                out.pages.add(page)
            }
            if (out.pages.isEmpty()) out.pages.add(mutableListOf())
            out
        }
    }
}
