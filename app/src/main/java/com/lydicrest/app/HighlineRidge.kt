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
private fun DrawScope.tree(x: Float,y: Float,k: Float) {
    translate(x,y) { scale(k, pivot = Offset.Zero) { drawPath(path("M0 0l-3 10 1-1-4 9 3-1-5 11 6-2v6h4v-6l6 2-5-11 3 1-4-9 1 1Z"), Ground) } }
}
private val night = Brush.linearGradient(0f to Ground,.32f to Color(0xff2b3540),.62f to Color(0xff596d82),
    .79f to Color(0xff97b4c7),1f to Ground,end = Offset(18.224f,272.28f))
private val curtain = Brush.verticalGradient(0f to Color(0x007c9ab1),.68f to Color(0x527c9ab1),
    1f to Color(0xc9bfe0ec),startY = -70f,endY = 111f)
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
            1 -> {
            drawPath(path("M-45 -70H480V38C350 1 290 148 183 102S53 42 -45 99Z"),curtain,alpha = 0.75f)
            drawPath(path("M-45 99 C53 42 76 56 183 102 S350 1 480 38"),Color(0xffbfe0ec),alpha = 0.26f,style = Stroke(0.8f))
            drawPath(path("M-45 96 C53 39 76 52 183 99.6 S350 -1 480 37"),Color(0xffbfe0ec),alpha = 0.248f,style = Stroke(0.8f))
            drawPath(path("M-45 93 C53 36 76 48 183 97.2 S350 -3 480 36"),Color(0xffbfe0ec),alpha = 0.23600000000000002f,style = Stroke(0.8f))
            drawPath(path("M-45 90 C53 33 76 44 183 94.8 S350 -5 480 35"),Color(0xffbfe0ec),alpha = 0.224f,style = Stroke(0.8f))
            drawPath(path("M-45 87 C53 30 76 40 183 92.4 S350 -7 480 34"),Color(0xffbfe0ec),alpha = 0.21200000000000002f,style = Stroke(0.8f))
            drawPath(path("M-45 84 C53 27 76 36 183 90 S350 -9 480 33"),Color(0xffbfe0ec),alpha = 0.2f,style = Stroke(0.8f))
            drawPath(path("M-45 81 C53 24 76 32 183 87.6 S350 -11 480 32"),Color(0xffbfe0ec),alpha = 0.188f,style = Stroke(0.8f))
            drawPath(path("M-45 78 C53 21 76 28 183 85.2 S350 -13 480 31"),Color(0xffbfe0ec),alpha = 0.176f,style = Stroke(0.8f))
            drawPath(path("M-45 75 C53 18 76 24 183 82.8 S350 -15 480 30"),Color(0xffbfe0ec),alpha = 0.164f,style = Stroke(0.8f))
            drawPath(path("M-45 72 C53 15 76 20 183 80.4 S350 -17 480 29"),Color(0xffbfe0ec),alpha = 0.15200000000000002f,style = Stroke(0.8f))
            drawPath(path("M-45 69 C53 12 76 16 183 78 S350 -19 480 28"),Color(0xffbfe0ec),alpha = 0.14f,style = Stroke(0.8f))
            drawPath(path("M-45 66 C53 9 76 12 183 75.6 S350 -21 480 27"),Color(0xffbfe0ec),alpha = 0.128f,style = Stroke(0.8f))
            drawPath(path("M-45 63 C53 6 76 8 183 73.2 S350 -23 480 26"),Color(0xffbfe0ec),alpha = 0.11599999999999999f,style = Stroke(0.8f))
            drawPath(path("M-45 60 C53 3 76 4 183 70.8 S350 -25 480 25"),Color(0xffbfe0ec),alpha = 0.10400000000000001f,style = Stroke(0.8f))
            drawPath(path("M-45 57 C53 0 76 0 183 68.4 S350 -27 480 24"),Color(0xffbfe0ec),alpha = 0.092f,style = Stroke(0.8f))
            drawPath(path("M-45 54 C53 -3 76 -4 183 66 S350 -29 480 23"),Color(0xffbfe0ec),alpha = 0.08000000000000002f,style = Stroke(0.8f))
            drawPath(path("M-45 51 C53 -6 76 -8 183 63.6 S350 -31 480 22"),Color(0xffbfe0ec),alpha = 0.068f,style = Stroke(0.8f))
            drawPath(path("M-45 48 C53 -9 76 -12 183 61.2 S350 -33 480 21"),Color(0xffbfe0ec),alpha = 0.055999999999999994f,style = Stroke(0.8f))
            drawPath(path("M-45 45 C53 -12 76 -16 183 58.800000000000004 S350 -35 480 20"),Color(0xffbfe0ec),alpha = 0.04400000000000001f,style = Stroke(0.8f))
            drawPath(path("M-45 42 C53 -15 76 -20 183 56.4 S350 -37 480 19"),Color(0xffbfe0ec),alpha = 0.032f,style = Stroke(0.8f))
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
            else -> {
            drawPath(path("M246 34a15 15 0 1 0 17 21 16 16 0 0 1-17-21"),Color(0xffe0edf5),alpha = 1f)
            drawPath(path("M0 154 57 136 85 150 104 133 149 154 206 114 227 133 253 120 286 142 355 125 392 92 417 105V270H0Z"),Color(0xff445566),alpha = 1f)
            drawPath(path("M70 202 187 143 219 158 255 134 268 141 318 108 336 141 374 118 408 134V270H0Z"),Color(0xff596d82),alpha = 1f)
            drawPath(path("M-10 225 70 175 123 180 161 159 186 163 241 131 254 134 285 111 322 79 339 100 351 104 382 141 418 149V275H0Z"),stone,alpha = 1f)
            drawPath(path("M174 175 241 131 254 134 285 111 322 79 292 123 294 114 271 143 275 132 248 155 257 140 241 139 204 168 212 156Z"),Color(0xff97b4c7),alpha = 1f)
            drawPath(path("M259 131 285 111 322 79 339 100 351 104 368 124 344 109 341 113 331 100 326 106 322 88 307 108 311 97 282 125 287 116Z"),Color(0xffe0edf5),alpha = 1f)
            drawPath(path("M322 89 330 127 339 134 347 154 322 129 315 141Z M343 116 390 159 355 144Z M288 135 252 170 276 159Z"),Color(0xff596d82),alpha = 0.56f)
            drawPath(path("M0 193 63 177 119 189 153 179 188 191 238 175 265 181 304 165 327 169 400 133V275H0"),Color(0xff2b3540),alpha = 1f)
            drawPath(path("M0 0H400V270H0Z"),ink,alpha = 1f)
            tree(-6f,200.50106310092215f,1f)
            tree(55f,202.94547945276523f,1.21f)
            tree(116f,199.9041859149327f,1.42f)
            tree(177f,212.58088704564275f,1.63f)
            tree(238f,191.11258231340145f,1.8399999999999999f)
            tree(299f,189.5115119058075f,1f)
            tree(360f,163.96495043304765f,1.21f)
            tree(9f,195.24641298807185f,1.42f)
            tree(70f,196.85968396530967f,1.63f)
            tree(131f,216.7523367149202f,1.8399999999999999f)
            tree(192f,202.00357610586164f,1f)
            tree(253f,203.77820281720363f,1.21f)
            tree(314f,176.83302338435325f,1.42f)
            tree(375f,177.5011302908223f,1.63f)
            tree(24f,189.93217825516356f,1.8399999999999999f)
            tree(85f,215.35322084090137f,1f)
            tree(146f,207.99699681850075f,1.21f)
            tree(207f,215.89568352842218f,1.42f)
            tree(268f,191.21098729199778f,1.63f)
            tree(329f,189.31810984243336f,1.8399999999999999f)
            tree(390f,166.52798044340727f,1f)
            tree(39f,209.4605964140758f,1.21f)
            tree(100f,208.35995066166765f,1.42f)
            tree(161f,223.63167677810054f,1.63f)
            tree(222f,204.31311977102592f,1.8399999999999999f)
            tree(283f,203.50555377234068f,1f)
            tree(344f,177.0600020390596f,1.21f)
            tree(405f,156.09783738662938f,1.42f)
            tree(54f,203.73807850475504f,1.63f)
            tree(115f,200.8266462451785f,1.8399999999999999f)
            tree(176f,213.6660664663843f,1f)
            tree(237f,192.32438563075556f,1.21f)
            tree(298f,190.76018643375625f,1.42f)
            tree(359f,165.1451191307285f,1.63f)
            tree(8f,195.99748047385955f,1.8399999999999999f)
            tree(69f,197.67769148053668f,1f)
            tree(130f,217.71440446028734f,1.21f)
            tree(191f,203.125778058786f,1.42f)
            tree(252f,205.00875530569834f,1.63f)
            tree(313f,178.07422866992673f,1.8399999999999999f)
            tree(374f,178.65077646040163f,1f)
            tree(23f,190.69029106285402f,1.21f)
            tree(84f,216.20146404976185f,1.42f)
            tree(145f,208.9996781069774f,1.63f)
            tree(206f,217.05166668748026f,1.8399999999999999f)
            tree(267f,192.45417369922703f,1f)
            tree(328f,190.54544807482242f,1.21f)
            tree(389f,167.64313481912458f,1.42f)
            tree(38f,210.2321704416037f,1.63f)
            tree(99f,209.2424548127643f,1.8399999999999999f)
            tree(160f,224.6749004902817f,1f)
            tree(221f,205.4987467859988f,1.21f)
            tree(282f,179.75492373955257f,1.42f)
            tree(343f,178.26744322187736f,1.63f)
            tree(404f,157.1754455747639f,1.8399999999999999f)
            tree(53f,204.52917260009417f,1f)
            tree(114f,201.7465278382611f,1.21f)
            tree(175f,214.74868612186697f,1.42f)
            tree(236f,193.53473286773513f,1.63f)
            tree(297f,192.00912558735644f,1.8399999999999999f)
            tree(358f,166.32716102367976f,1f)
            tree(7f,196.74831196475034f,1.21f)
            tree(68f,198.49384673476126f,1.42f)
            tree(129f,218.6737885831564f,1.63f)
            tree(190f,204.24560222580433f,1.8399999999999999f)
            tree(251f,206.23824344322318f,1f)
            tree(312f,179.31613406336731f,1.21f)
            tree(373f,179.80259052257088f,1.42f)
            tree(22f,191.44773158379607f,1.63f)
            tree(83f,217.04755682326723f,1.8399999999999999f)
            drawPath(path("M0 212Q120 252 219 231T412 180V275H0Z"),Color(0xff141618),alpha = 1f)
            drawPath(path("M0 0H400V270H0Z"),fade,alpha = 1f)
            }
            }
        }
    }
}
