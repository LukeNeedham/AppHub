package com.lukeneedham.apphub.domain

/**
 * What a new project is built with, which decides how the workflow `new_app.yml` sets it up (`docs/create-app.md` in
 * ci-workflows). There is no default: the user chooses. [id] is the `stack` input of the workflow, and the `stack` of the
 * project in `apps.json` there, so the ids must match its `choice` options.
 */
enum class NewAppStack(val id: String, val title: String, val description: String) {
    Kmp(
        id = "kmp",
        title = "Kotlin Multiplatform",
        description = "An Android app, which can also build for iOS and the web.",
    ),
    Webview(
        id = "webview",
        title = "WebView wrapper",
        description = "An Android app that is only a WebView around one web page, with the shared ad blocker.",
    ),
    NextJs(
        id = "next-js",
        title = "Next.js",
        description = "A website only, with no Android app. Every pull request gets a preview on Vercel.",
    ),
    WebToy(
        id = "web-toy",
        title = "Web toy",
        description = "A cheap, disposable web app with no architecture to follow. Only a preview on Vercel for every pull request.",
    ),
    Blank(
        id = "blank",
        title = "Blank",
        description = "Only a repo with a README, for something that is not code. No builds and no CI.",
    ),
    ;

    /** Whether the project has an Android package (`com.lukeneedham.<name>`): a website has none. */
    val hasAndroidPackage: Boolean get() = this == Kmp || this == Webview

    /** Whether the project is set up on Vercel by the workflow, which a website and a toy are. */
    val isOnVercel: Boolean get() = this == NextJs || this == WebToy

    /** The description of the GitHub repo of the project [name], as `create_repo` of `scripts/new_app.py` words it. */
    fun repoDescription(name: String): String = when (this) {
        Kmp -> "$name, an Android app"
        Webview -> "$name, an Android app that wraps a web page"
        NextJs -> "$name, a website"
        WebToy -> "$name, a web toy"
        Blank -> "$name, a blank project"
    }
}
