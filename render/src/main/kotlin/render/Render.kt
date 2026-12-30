package render

import com.sarthakhp.pockettools.ui.Direction

/** Renders every screen state to renders/all: light, dark, and large text. */
fun main() {
    for ((name, screen) in screens) {
        shot("all/$name-light", Direction.GALLERY, content = screen)
        shot("all/$name-dark", Direction.GALLERY, dark = true, content = screen)
        shot("all/$name-large", Direction.GALLERY, fontScale = 1.3f, content = screen)
    }
}
