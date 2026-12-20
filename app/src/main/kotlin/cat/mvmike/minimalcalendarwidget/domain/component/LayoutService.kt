// Copyright (c) 2016, Miquel Martí <miquelmarti111@gmail.com>
// See LICENSE for licensing information
package cat.mvmike.minimalcalendarwidget.domain.component

import android.content.Context
import android.content.res.ColorStateList
import android.os.Build
import android.widget.RemoteViews
import cat.mvmike.minimalcalendarwidget.R
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Theme
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.Transparency
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.TransparencyRange
import cat.mvmike.minimalcalendarwidget.domain.configuration.item.withTransparency
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.GraphicResolver
import cat.mvmike.minimalcalendarwidget.infrastructure.resolver.GraphicResolver.setAsBackground

object LayoutService {

    fun draw(
        context: Context,
        widgetRemoteView: RemoteViews,
        widgetTheme: Theme,
        transparency: Transparency
    ) {
        val backgroundColour = GraphicResolver.getColourAsString(context, widgetTheme.mainBackground)
        val transparencyRange = TransparencyRange.COMPLETE

        val colour = backgroundColour.withTransparency(transparency, transparencyRange)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // The view reapplies its tint when Launcher3 restores the background after an app transition.
            widgetRemoteView.setColorStateList(R.id.widget_layout, "setBackgroundTintList", ColorStateList.valueOf(colour))
        } else {
            colour.setAsBackground(widgetRemoteView, R.id.widget_layout)
        }
    }
}