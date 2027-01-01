package com.lydicrest.app

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.activity.compose.BackHandler
import com.lydicrest.app.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter

// Vector layers transcribed from Highline/Assets/ridge.svg, 400 × 270 user space.
// Cache geometry once and composite the three moving layers independently.
private val geometry = mutableMapOf<String, Path>()
internal fun path(d: String): Path = geometry.getOrPut(d) { PathParser().parsePathString(d).toPath() }
internal fun DrawScope.tree(x: Float,y: Float,k: Float,color: Color = Ground) {
    translate(x,y) { scale(k, pivot = Offset.Zero) { drawPath(path("M0 0l-3 10 1-1-4 9 3-1-5 11 6-2v6h4v-6l6 2-5-11 3 1-4-9 1 1Z"), color) } }
}
private val night = Brush.linearGradient(0f to Ground,.32f to Color(0xff2b3540),.62f to Color(0xff596d82),
    .79f to Color(0xff97b4c7),1f to Ground,end = Offset(18.224f,272.28f))
private val stone = Brush.linearGradient(0f to Color(0xff596d82),.54f to Color(0xff2b3540),
    1f to Ground, start = Offset(-10f,79f), end = Offset(8.58f,282.38f))
private val ink = Brush.horizontalGradient(0f to Ground,.2f to Ground.copy(alpha = .85f),
    .64f to Ground.copy(alpha = 0f),endX = 400f)
private val fade = Brush.verticalGradient(0f to Ground,.24f to Ground.copy(alpha = 0f),
    .84f to Ground.copy(alpha = 0f),1f to Ground,endY = 270f)
private val haze = Brush.radialGradient(listOf(Color(0x9497b4c7),Color(0x0097b4c7)),Offset(303f,151f),96f)

@Composable internal fun Ridge(modifier: Modifier, layer: Int) {
    Canvas(modifier) {
        scale(size.width / 400f, size.height / 270f, Offset.Zero) {
            when (layer) {
            0 -> {
            drawPath(path("M0 0H400V270H0Z"),night,alpha = 1f)
            scale(170f/96f,1f,Offset(303f,151f)) { drawCircle(haze,96f,Offset(303f,151f)) }
            }
            2 -> {
            drawPath(path("M70 205 Q195 142 270 62 T485 48"),Color(0xff9dbed1),alpha = 0.18f,style = Stroke(1.6f))
            drawPath(path("M70 203 Q195 140 270 61.2 T485 49.7"),Color(0xff9dbed1),alpha = 0.174f,style = Stroke(1.6f))
            drawPath(path("M70 201 Q195 138 270 60.4 T485 51.4"),Color(0xff9dbed1),alpha = 0.16799999999999998f,style = Stroke(1.6f))
            drawPath(path("M70 199 Q195 136 270 59.6 T485 53.1"),Color(0xff9dbed1),alpha = 0.16199999999999998f,style = Stroke(1.6f))
            drawPath(path("M70 197 Q195 134 270 58.8 T485 54.8"),Color(0xff9dbed1),alpha = 0.156f,style = Stroke(1.6f))
            drawPath(path("M70 195 Q195 132 270 58 T485 56.5"),Color(0xff9dbed1),alpha = 0.15f,style = Stroke(1.6f))
            drawPath(path("M70 193 Q195 130 270 57.2 T485 58.2"),Color(0xff9dbed1),alpha = 0.144f,style = Stroke(1.6f))
            drawPath(path("M70 191 Q195 128 270 56.4 T485 59.9"),Color(0xff9dbed1),alpha = 0.13799999999999998f,style = Stroke(1.6f))
            drawPath(path("M70 189 Q195 126 270 55.6 T485 61.6"),Color(0xff9dbed1),alpha = 0.132f,style = Stroke(1.6f))
            drawPath(path("M70 187 Q195 124 270 54.8 T485 63.3"),Color(0xff9dbed1),alpha = 0.126f,style = Stroke(1.6f))
            drawPath(path("M70 185 Q195 122 270 54 T485 65"),Color(0xff9dbed1),alpha = 0.12f,style = Stroke(1.6f))
            drawPath(path("M70 183 Q195 120 270 53.2 T485 66.7"),Color(0xff9dbed1),alpha = 0.11399999999999999f,style = Stroke(1.6f))
            drawPath(path("M70 181 Q195 118 270 52.4 T485 68.4"),Color(0xff9dbed1),alpha = 0.10799999999999998f,style = Stroke(1.6f))
            drawPath(path("M70 179 Q195 116 270 51.6 T485 70.1"),Color(0xff9dbed1),alpha = 0.102f,style = Stroke(1.6f))
            drawPath(path("M70 177 Q195 114 270 50.8 T485 71.8"),Color(0xff9dbed1),alpha = 0.09599999999999999f,style = Stroke(1.6f))
            drawPath(path("M70 175 Q195 112 270 50 T485 73.5"),Color(0xff9dbed1),alpha = 0.09f,style = Stroke(1.6f))
            drawPath(path("M70 173 Q195 110 270 49.2 T485 75.2"),Color(0xff9dbed1),alpha = 0.08399999999999999f,style = Stroke(1.6f))
            drawPath(path("M70 171 Q195 108 270 48.4 T485 76.9"),Color(0xff9dbed1),alpha = 0.07799999999999999f,style = Stroke(1.6f))
            drawPath(path("M70 169 Q195 106 270 47.6 T485 78.6"),Color(0xff9dbed1),alpha = 0.072f,style = Stroke(1.6f))
            drawPath(path("M70 167 Q195 104 270 46.8 T485 80.3"),Color(0xff9dbed1),alpha = 0.06599999999999999f,style = Stroke(1.6f))
            drawPath(path("M70 165 Q195 102 270 46 T485 82"),Color(0xff9dbed1),alpha = 0.06f,style = Stroke(1.6f))
            drawPath(path("M70 163 Q195 100 270 45.2 T485 83.69999999999999"),Color(0xff9dbed1),alpha = 0.05399999999999999f,style = Stroke(1.6f))
            drawPath(path("M70 161 Q195 98 270 44.4 T485 85.4"),Color(0xff9dbed1),alpha = 0.04799999999999999f,style = Stroke(1.6f))
            drawPath(path("M70 159 Q195 96 270 43.599999999999994 T485 87.1"),Color(0xff9dbed1),alpha = 0.04199999999999998f,style = Stroke(1.6f))
            drawPath(path("M70 157 Q195 94 270 42.8 T485 88.8"),Color(0xff9dbed1),alpha = 0.035999999999999976f,style = Stroke(1.6f))
            drawPath(path("M70 155 Q195 92 270 42 T485 90.5"),Color(0xff9dbed1),alpha = 0.03f,style = Stroke(1.6f))
            }
            3 -> {
            drawCircle(Ink,1f,Offset(12f,8f),0.35f)
            drawCircle(Ink,0.59f,Offset(169f,28f),0.45999999999999996f)
            drawCircle(Ink,0.59f,Offset(326f,82f),0.57f)
            drawCircle(Ink,0.59f,Offset(103f,38f),0.6799999999999999f)
            drawCircle(Ink,0.59f,Offset(260f,28f),0.79f)
            drawCircle(Ink,0.59f,Offset(37f,52f),0.9f)
            drawCircle(Ink,0.59f,Offset(194f,110f),0.35f)
            drawCircle(Ink,0.59f,Offset(351f,70f),0.45999999999999996f)
            drawCircle(Ink,0.59f,Offset(128f,64f),0.57f)
            drawCircle(Ink,1f,Offset(285f,92f),0.6799999999999999f)
            drawCircle(Ink,0.59f,Offset(62f,22f),0.79f)
            drawCircle(Ink,0.59f,Offset(219f,118f),0.9f)
            drawCircle(Ink,0.59f,Offset(376f,116f),0.35f)
            drawCircle(Ink,0.59f,Offset(153f,16f),0.45999999999999996f)
            drawCircle(Ink,0.59f,Offset(310f,82f),0.57f)
            drawCircle(Ink,0.59f,Offset(87f,50f),0.6799999999999999f)
            drawCircle(Ink,0.59f,Offset(244f,52f),0.79f)
            drawCircle(Ink,0.59f,Offset(21f,88f),0.9f)
            drawCircle(Ink,1f,Offset(178f,26f),0.35f)
            drawCircle(Ink,0.59f,Offset(335f,130f),0.45999999999999996f)
            drawCircle(Ink,0.59f,Offset(112f,136f),0.57f)
            drawCircle(Ink,0.59f,Offset(269f,44f),0.6799999999999999f)
            drawCircle(Ink,0.59f,Offset(46f,118f),0.79f)
            drawCircle(Ink,0.59f,Offset(203f,94f),0.9f)
            drawCircle(Ink,0.59f,Offset(360f,104f),0.35f)
            drawCircle(Ink,0.59f,Offset(137f,16f),0.45999999999999996f)
            drawCircle(Ink,0.59f,Offset(294f,94f),0.57f)
            drawCircle(Ink,1f,Offset(71f,74f),0.6799999999999999f)
            drawCircle(Ink,0.59f,Offset(228f,88f),0.79f)
            drawCircle(Ink,0.59f,Offset(385f,136f),0.9f)
            drawCircle(Ink,0.59f,Offset(162f,86f),0.35f)
            drawCircle(Ink,0.59f,Offset(319f,70f),0.45999999999999996f)
            drawCircle(Ink,0.59f,Offset(96f,88f),0.57f)
            drawCircle(Ink,0.59f,Offset(253f,8f),0.6799999999999999f)
            drawCircle(Ink,0.59f,Offset(30f,94f),0.79f)
            drawCircle(Ink,0.59f,Offset(187f,82f),0.9f)
            drawCircle(Ink,1f,Offset(344f,104f),0.35f)
            drawCircle(Ink,0.59f,Offset(121f,28f),0.45999999999999996f)
            drawCircle(Ink,0.59f,Offset(278f,118f),0.57f)
            drawCircle(Ink,0.59f,Offset(55f,110f),0.6799999999999999f)
            drawCircle(Ink,0.59f,Offset(212f,136f),0.79f)
            drawCircle(Ink,0.59f,Offset(369f,64f),0.9f)
            drawCircle(Ink,0.59f,Offset(146f,26f),0.35f)
            drawCircle(Ink,0.59f,Offset(303f,22f),0.45999999999999996f)
            drawCircle(Ink,0.59f,Offset(80f,52f),0.57f)
            drawCircle(Ink,1f,Offset(237f,116f),0.6799999999999999f)
            drawCircle(Ink,0.59f,Offset(14f,82f),0.79f)
            drawCircle(Ink,0.59f,Offset(171f,82f),0.9f)
            drawCircle(Ink,0.59f,Offset(328f,116f),0.35f)
            drawCircle(Ink,0.59f,Offset(105f,52f),0.45999999999999996f)
            drawCircle(Ink,0.59f,Offset(262f,22f),0.57f)
            drawCircle(Ink,0.59f,Offset(39f,26f),0.6799999999999999f)
            drawCircle(Ink,0.59f,Offset(196f,64f),0.79f)
            drawCircle(Ink,0.59f,Offset(353f,136f),0.9f)
            drawCircle(Ink,1f,Offset(130f,110f),0.35f)
            drawCircle(Ink,0.59f,Offset(287f,118f),0.45999999999999996f)
            drawCircle(Ink,0.59f,Offset(64f,28f),0.57f)
            drawCircle(Ink,0.59f,Offset(221f,104f),0.6799999999999999f)
            drawCircle(Ink,0.59f,Offset(378f,82f),0.79f)
            drawCircle(Ink,0.59f,Offset(155f,94f),0.9f)
            drawCircle(Ink,0.59f,Offset(312f,8f),0.35f)
            drawCircle(Ink,0.59f,Offset(89f,88f),0.45999999999999996f)
            drawCircle(Ink,0.59f,Offset(246f,70f),0.57f)
            drawCircle(Ink,1f,Offset(23f,86f),0.6799999999999999f)
            drawCircle(Ink,0.59f,Offset(180f,136f),0.79f)
            drawCircle(Ink,0.59f,Offset(337f,88f),0.9f)
            drawCircle(Ink,0.59f,Offset(114f,74f),0.35f)
            drawCircle(Ink,0.59f,Offset(271f,94f),0.45999999999999996f)
            drawCircle(Ink,0.59f,Offset(48f,16f),0.57f)
            drawCircle(Ink,0.59f,Offset(205f,104f),0.6799999999999999f)
            drawCircle(Ink,0.59f,Offset(362f,94f),0.79f)
            drawCircle(Ink,0.59f,Offset(139f,118f),0.9f)
            drawCircle(Ink,1f,Offset(296f,44f),0.35f)
            }
            4 -> {
            drawPath(path("M246 34a15 15 0 1 0 17 21 16 16 0 0 1-17-21"),Color(0xffe0edf5),alpha = 1f)
            drawPath(path("M0 154 57 136 85 150 104 133 149 154 206 114 227 133 253 120 286 142 355 125 392 92 417 105V270H0Z"),Color(0xff445566),alpha = 1f)
            drawPath(path("M70 202 187 143 219 158 255 134 268 141 318 108 336 141 374 118 408 134V270H0Z"),Color(0xff596d82),alpha = 1f)
            drawPath(path("M-10 225 70 175 123 180 161 159 186 163 241 131 254 134 285 111 322 79 339 100 351 104 382 141 418 149V275H0Z"),stone,alpha = 1f)
            drawPath(path("M174 175 241 131 254 134 285 111 322 79 292 123 294 114 271 143 275 132 248 155 257 140 241 139 204 168 212 156Z"),Color(0xff97b4c7),alpha = 1f)
            drawPath(path("M259 131 285 111 322 79 339 100 351 104 368 124 344 109 341 113 331 100 326 106 322 88 307 108 311 97 282 125 287 116Z"),Color(0xffe0edf5),alpha = 1f)
            drawPath(path("M322 89 330 127 339 134 347 154 322 129 315 141Z M343 116 390 159 355 144Z M288 135 252 170 276 159Z"),Color(0xff596d82),alpha = 0.56f)
            drawPath(path("M0 193 63 177 119 189 153 179 188 191 238 175 265 181 304 165 327 169 400 133V275H0"),Color(0xff2b3540),alpha = 1f)
            drawPath(path("M0 0H400V270H0Z"),ink,alpha = 1f)
            }
            else -> {
            repeat(70) { i ->
                val x = (i * 61 % 412 - 6).toFloat()
                val y = if (x < 120) 224f - x * .12f + (i * 17 % 16)
                    else 202f + 23f * kotlin.math.sin(x / 92f) - (i * 37 % 25)
                tree(x, y, 1f + i % 5 * .21f)
            }
            drawPath(path("M0 234Q120 251 219 231T412 180V275H0Z"),Color(0xff141618),alpha = 1f)
            drawPath(path("M0 0H400V270H0Z"),fade,alpha = 1f)
            }
            }
        }
    }
}
