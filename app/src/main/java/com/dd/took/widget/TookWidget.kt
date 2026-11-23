package com.dd.took.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.dd.took.data.local.TookDatabase
import com.dd.took.presentation.MainActivity
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.util.tr
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TookWidget : GlanceAppWidget() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun database(): TookDatabase
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val bufferCount = withContext(Dispatchers.IO) {
            runCatching {
                val entryPoint = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    WidgetEntryPoint::class.java,
                )
                entryPoint.database().taskDao().getBufferedCount()
            }.getOrDefault(0)
        }

        provideContent {
            WidgetContent(bufferCount = bufferCount, context = context)
        }
    }
}

@Composable
private fun WidgetContent(bufferCount: Int, context: Context) {
    val colors = LocalTookColors.current

    val captureIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(colors.accent)
            .clickable(actionStartActivity(captureIntent)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (bufferCount > 0) tr("${bufferCount}개", "${bufferCount}") else "+",
                style = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = androidx.glance.unit.ColorProvider(Color.White),
                ),
            )
            if (bufferCount > 0) {
                Text(
                    text = tr("나중에", "Later"),
                    style = TextStyle(
                        fontSize = 11.sp,
                        color = androidx.glance.unit.ColorProvider(Color.White.copy(alpha = 0.8f)),
                    ),
                )
            }
        }
    }
}
