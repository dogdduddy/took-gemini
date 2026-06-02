package com.dd.took.presentation.help

import androidx.lifecycle.ViewModel
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.analytics.AnalyticsLogger
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class HelpViewModel @Inject constructor(
    private val analyticsLogger: AnalyticsLogger,
) : ViewModel() {

    fun onFaqExpanded(id: String, title: String) {
        analyticsLogger.logEvent(
            AnalyticsEvents.FAQ_TOGGLED,
            mapOf(
                AnalyticsEvents.Param.FAQ_ID to id,
                AnalyticsEvents.Param.FAQ_TITLE to title,
            ),
        )
    }

    fun onContactClicked() {
        analyticsLogger.logEvent(AnalyticsEvents.FAQ_CONTACT_CLICKED)
    }
}
