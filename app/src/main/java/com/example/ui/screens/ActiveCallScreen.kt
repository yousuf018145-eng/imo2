package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.ActiveCallState
import com.example.ui.ImoViewModel

@Composable
fun ActiveCallScreen(
    viewModel: ImoViewModel
) {
    val callState by viewModel.activeCallState.collectAsStateWithLifecycle()
    val state = callState ?: return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .testTag("active_call_overlay")
    ) {
        // VIDEO CALL STREAMS
        if (state.callType == "VIDEO") {
            // Main video feed container (Remote client stream)
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (state.status == "CONNECTED") {
                    if (state.isScreenSharing) {
                        // Screen sharing active representation
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(Icons.Default.ScreenShare, contentDescription = null, tint = Color(0xFF1E88E5), modifier = Modifier.size(72.dp))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "You are sharing your screen",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    } else {
                        // Render simulated HD video call grid lines using Canvas
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A)),
                                    radius = size.minDimension
                                )
                            )
                        }
                        
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(100.dp))
                            Text(
                                text = "Simulated HD WebRTC Remote Video Stream",
                                color = Color.LightGray.copy(alpha = 0.5f),
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    // Pre-connection loading
                    Text(
                        text = "Establishing WebRTC signalling channel...",
                        color = Color.LightGray,
                        fontSize = 14.sp
                    )
                }

                // PICTURE-IN-PICTURE (Local Video Stream Overlay)
                if (state.status == "CONNECTED" && !state.isScreenSharing) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 48.dp, end = 24.dp)
                            .size(110.dp, 160.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF334155))
                            .border(1.5.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (state.isCameraFront) Icons.Default.CameraFront else Icons.Default.CameraRear,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Your Feed", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(if (state.isCameraFront) "Front Cam" else "Rear Cam", color = Color.LightGray, fontSize = 9.sp)
                        }
                    }
                }
            }
        } else {
            // VOICE CALL CANVAS BACKGROUND
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1E293B), Color(0xFF020617))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF334155)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(64.dp))
                    }
                }
            }
        }

        // TOP CALLING DETAILS OVERLAY
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = state.contactName,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = when (state.status) {
                        "CONNECTED" -> Color(0xFF4CAF50)
                        "CALLING", "RINGING" -> Color(0xFFFFB300)
                        else -> Color.Gray
                    },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = state.status,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                if (state.status == "CONNECTED") {
                    Text(
                        text = formatDuration(state.durationSeconds),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }

            // Connection Quality and Security Headers
            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color(0xFF81C784), modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("End-to-End Encrypted", color = Color(0xFF81C784), fontSize = 11.sp)
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Icon(Icons.Default.Hd, contentDescription = null, tint = Color(0xFF1E88E5), modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (state.isLowBandwidthMode) "Low-Bandwidth Mode" else "HD audio/video", color = Color(0xFF1E88E5), fontSize = 11.sp)
            }
        }

        // BOTTOM CONTROLS OVERLAY
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Video options row (Screen share, Low bandwidth)
                if (state.callType == "VIDEO" && state.status == "CONNECTED") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        // Screen share
                        IconButtonWithLabel(
                            icon = if (state.isScreenSharing) Icons.Default.StopScreenShare else Icons.Default.ScreenShare,
                            label = if (state.isScreenSharing) "Stop Share" else "Share Screen",
                            active = state.isScreenSharing,
                            onClick = { viewModel.toggleScreenShare() }
                        )

                        // Low Bandwidth Mode Toggle
                        IconButtonWithLabel(
                            icon = Icons.Default.SettingsInputAntenna,
                            label = "Low Bandwidth",
                            active = state.isLowBandwidthMode,
                            onClick = { viewModel.toggleLowBandwidthMode() }
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(bottom = 16.dp))
                }

                // Core control actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mute audio
                    IconButtonWithLabel(
                        icon = if (state.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        label = "Mute",
                        active = state.isMuted,
                        onClick = { viewModel.toggleMute() }
                    )

                    // End call Button
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.Red)
                            .clickable { viewModel.endCall() }
                            .testTag("end_call_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = "End Call", tint = Color.White, modifier = Modifier.size(28.dp))
                    }

                    // Speaker / Camera Switch
                    if (state.callType == "VIDEO" && state.status == "CONNECTED") {
                        IconButtonWithLabel(
                            icon = Icons.Default.Cameraswitch,
                            label = "Switch Cam",
                            active = false,
                            onClick = { viewModel.toggleCamera() }
                        )
                    } else {
                        IconButtonWithLabel(
                            icon = if (state.isSpeakerOn) Icons.Default.VolumeUp else Icons.Default.VolumeDown,
                            label = "Speaker",
                            active = state.isSpeakerOn,
                            onClick = { viewModel.toggleSpeaker() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IconButtonWithLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (active) Color(0xFF1E88E5) else Color.White.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
