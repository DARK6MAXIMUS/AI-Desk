package com.adesk.app.di

object AppGraph {
    lateinit var container: AppContainer
        private set

    fun init(container: AppContainer) {
        this.container = container
    }
}
