package com.goesplayer.core.designsystem.component

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo

@Stable
class UserMessageArea {

    var bounds: Rect? by mutableStateOf(null)
        private set

    fun update(bounds: Rect) {
        this.bounds = bounds
    }

    fun clear() {
        bounds = null
    }
}

val LocalUserMessageArea = staticCompositionLocalOf { UserMessageArea() }

fun Modifier.userMessageArea(area: UserMessageArea): Modifier = this then UserMessageAreaElement(area)

private data class UserMessageAreaElement(val area: UserMessageArea) : ModifierNodeElement<UserMessageAreaNode>() {

    override fun create() = UserMessageAreaNode(area)

    override fun InspectorInfo.inspectableProperties() {
        name = "userMessageArea"
    }

    override fun update(node: UserMessageAreaNode) {
        if (node.area !== area) {
            node.area.clear()
            node.area = area
        }
    }
}

private class UserMessageAreaNode(var area: UserMessageArea) : Modifier.Node(), GlobalPositionAwareModifierNode {

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        area.update(coordinates.boundsInRoot())
    }

    override fun onDetach() {
        area.clear()
    }
}
