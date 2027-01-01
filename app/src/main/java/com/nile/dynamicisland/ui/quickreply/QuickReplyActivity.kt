package com.nile.dynamicisland.ui.quickreply

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nile.dynamicisland.core.notifications.NotificationActionRegistry
import com.nile.dynamicisland.core.state.IslandStateHolder
import com.nile.dynamicisland.ui.theme.DynamicIslandTheme
import com.nile.dynamicisland.ui.theme.InterFontFamily
import com.nile.dynamicisland.ui.theme.IslandColors

/**
 * Lightweight translucent dialog activity for typing a custom reply with the system keyboard
 * without altering focusability flags on the persistent TYPE_ACCESSIBILITY_OVERLAY window.
 */
class QuickReplyActivity : ComponentActivity() {
    companion object {
        const val EXTRA_ACTIVITY_ID = "extra_activity_id"
        const val EXTRA_SENDER = "extra_sender"
        const val EXTRA_SIMULATED = "extra_simulated"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val activityId = intent.getStringExtra(EXTRA_ACTIVITY_ID).orEmpty()
        val sender = intent.getStringExtra(EXTRA_SENDER).orEmpty()
        val isSimulated = intent.getBooleanExtra(EXTRA_SIMULATED, true)

        setContent {
            DynamicIslandTheme {
                var text by remember { mutableStateOf("") }
                val focusRequester = remember { FocusRequester() }

                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.52f))
                            .imePadding()
                            .clickable { finish() },
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(top = 48.dp, start = 16.dp, end = 16.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(IslandColors.PureBlack)
                                .border(1.dp, IslandColors.BorderSubtle, RoundedCornerShape(24.dp))
                                .clickable(enabled = false) {}
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "رد سريع على $sender",
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = text,
                                onValueChange = { text = it },
                                placeholder = { Text("اكتب رسالتك هنا...", color = IslandColors.TextMuted) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                                singleLine = false,
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = IslandColors.AccentCyan,
                                    unfocusedBorderColor = IslandColors.BorderSubtle,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    cursorColor = IslandColors.AccentCyan
                                )
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { finish() },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White.copy(alpha = 0.12f),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("إلغاء", fontFamily = InterFontFamily)
                                }
                                Button(
                                    onClick = {
                                        val clean = text.trim()
                                        if (clean.isNotEmpty()) {
                                            if (!isSimulated) {
                                                val ok = NotificationActionRegistry.sendQuickReply(this@QuickReplyActivity, activityId, clean)
                                                if (ok) {
                                                    IslandStateHolder.sendQuickReply(activityId, clean)
                                                } else {
                                                    IslandStateHolder.showFeedback("تعذّر إرسال الرد عبر هذا التطبيق")
                                                }
                                            } else {
                                                IslandStateHolder.sendQuickReply(activityId, clean)
                                            }
                                            finish()
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = IslandColors.AccentGreen,
                                        contentColor = Color.Black
                                    )
                                ) {
                                    Text("إرسال", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
