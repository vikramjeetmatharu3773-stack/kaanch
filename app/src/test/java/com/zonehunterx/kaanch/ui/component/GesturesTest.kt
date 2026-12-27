package com.zonehunterx.kaanch.ui.component

import com.zonehunterx.kaanch.ui.component.resolveSwipeGesture
import org.junit.Test

class GesturesTest {

    @Test
    fun `resolveSwipeGesture maps modes`() {
        assert(resolveSwipeGesture("playNext") == com.zonehunterx.kaanch.ui.component.GestureAction.PLAY_NEXT)
        assert(resolveSwipeGesture("enqueue") == com.zonehunterx.kaanch.ui.component.GestureAction.ENQUEUE)
        assert(resolveSwipeGesture("favorite") == com.zonehunterx.kaanch.ui.component.GestureAction.FAVORITE)
        assert(resolveSwipeGesture("open") == com.zonehunterx.kaanch.ui.component.GestureAction.OPEN)
        assert(resolveSwipeGesture("skip") == com.zonehunterx.kaanch.ui.component.GestureAction.SKIP)
        assert(resolveSwipeGesture("unknown") == com.zonehunterx.kaanch.ui.component.GestureAction.NONE)
    }
}
