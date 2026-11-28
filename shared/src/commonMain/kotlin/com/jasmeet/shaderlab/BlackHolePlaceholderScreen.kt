package com.jasmeet.shaderlab

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jasmeet.shaderlab.ui.AmberAccent
import com.jasmeet.shaderlab.ui.AmberContainer
import com.jasmeet.shaderlab.ui.BlackHoleArtwork
import com.jasmeet.shaderlab.ui.GlassBorder
import com.jasmeet.shaderlab.ui.GlassElevated
import com.jasmeet.shaderlab.ui.GlassSurface
import com.jasmeet.shaderlab.ui.HudIconButton
import com.jasmeet.shaderlab.ui.SpaceBackground
import com.jasmeet.shaderlab.ui.StatusPill
import org.jetbrains.compose.resources.painterResource
import shaderlab.shared.generated.resources.Res
import shaderlab.shared.generated.resources.ic_back

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlackHolePlaceholderScreen(
    onBack: () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceBackground),
    ) {
        BlackHoleArtwork(
            animate = true,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // TOP HUD matching MandelbrotTopHud
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HudIconButton(
                    icon = Res.drawable.ic_back,
                    contentDescription = "Back to menu",
                    onClick = onBack,
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "BLACK HOLE",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp,
                                maxLines = 1,
                            )
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(AmberAccent),
                            )
                            Text(
                                text = "PLACEHOLDER",
                                color = AmberAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                            )
                        }

                        Spacer(Modifier.height(2.dp))

                        Text(
                            text = "GARGANTUA · RELATIVISTIC LENSING",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Bottom glassmorphic placeholder card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = GlassElevated,
                    border = BorderStroke(1.dp, GlassBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        StatusPill(
                            text = "COMING SOON · PLACEHOLDER",
                            accentColor = AmberAccent,
                            containerColor = AmberContainer,
                            borderColor = AmberAccent.copy(alpha = 0.45f),
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "Interstellar Black Hole",
                            color = Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "This space is reserved for a real-time raymarched Schwarzschild black hole with gravitational lensing, photon-sphere distortion, and an orbiting accretion disk.",
                            color = Color.White.copy(alpha = 0.70f),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(14.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("Photon Sphere", "Accretion Disk", "Spacetime Warp").forEach { item ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .border(1.dp, GlassBorder, RoundedCornerShape(50))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = item,
                                        color = Color.White.copy(alpha = 0.76f),
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        Surface(
                            onClick = onBack,
                            shape = RoundedCornerShape(50),
                            color = AmberContainer,
                            border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.5f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_back),
                                    contentDescription = null,
                                    tint = AmberAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Back to Menu",
                                    color = AmberAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(
    name = "Black Hole - Phone",
    showBackground = true,
    backgroundColor = 0xFF05060A,
    widthDp = 412,
    heightDp = 915,
)
@Composable
private fun BlackHolePlaceholderPhonePreview() {
    BlackHolePlaceholderScreen(onBack = {})
}

@Preview(
    name = "Black Hole - Wide",
    showBackground = true,
    backgroundColor = 0xFF05060A,
    widthDp = 960,
    heightDp = 640,
)
@Composable
private fun BlackHolePlaceholderWidePreview() {
    BlackHolePlaceholderScreen(onBack = {})
}

