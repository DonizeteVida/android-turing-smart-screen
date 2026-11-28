package com.turing.smart.screen

class TuringSmartScreen {
    companion object {
        init {
            System.loadLibrary("turingsmartscreenandroid")
        }

        @JvmStatic
        external fun init()

        @JvmStatic
        external fun helloWorld(): String

        @JvmStatic
        external fun debug(fd: Int)
    }
}