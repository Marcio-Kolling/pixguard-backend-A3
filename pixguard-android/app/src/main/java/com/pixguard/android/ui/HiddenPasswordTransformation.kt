package com.pixguard.android.ui

import android.graphics.Rect
import android.text.method.TransformationMethod
import android.view.View

internal object HiddenPasswordTransformation : TransformationMethod {
    override fun getTransformation(source: CharSequence, view: View): CharSequence = MaskedCharacters(source)
    override fun onFocusChanged(view: View, sourceText: CharSequence, focused: Boolean,
                                direction: Int, previouslyFocusedRect: Rect?) = Unit
}
