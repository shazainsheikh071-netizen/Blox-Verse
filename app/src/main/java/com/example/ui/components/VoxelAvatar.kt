package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AvatarFace
import com.example.data.AvatarHat
import com.example.data.MeepAccessory
import com.example.data.parseHexColor

@Composable
fun VoxelAvatarView(
    bodyColorHex: String,
    shirtColorHex: String,
    hatRaw: String,
    faceRaw: String,
    meepColorHex: String? = null,
    meepAccessoryRaw: String = MeepAccessory.NONE.name,
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    val bodyColor = parseHexColor(bodyColorHex, Color(0xFF38BDF8))
    val shirtColor = parseHexColor(shirtColorHex, Color(0xFFFF477E))
    val hat = AvatarHat.fromRaw(hatRaw)
    val face = AvatarFace.fromRaw(faceRaw)
    val meepColor = meepColorHex?.let { parseHexColor(it, Color(0xFFF472B6)) }
    val meepAcc = MeepAccessory.fromRaw(meepAccessoryRaw)

    Canvas(modifier = modifier.size(size)) {
        drawVoxelCharacter(
            topLeft = Offset.Zero,
            canvasSize = this.size,
            bodyColor = bodyColor,
            shirtColor = shirtColor,
            hat = hat,
            face = face,
            alive = true
        )
        if (meepColor != null) {
            drawMeepPet(
                center = Offset(this.size.width * 0.84f, this.size.height * 0.72f),
                radius = this.size.minDimension * 0.14f,
                color = meepColor,
                accessory = meepAcc
            )
        }
    }
}

fun DrawScope.drawVoxelCharacter(
    topLeft: Offset,
    canvasSize: Size,
    bodyColor: Color,
    shirtColor: Color,
    hat: AvatarHat,
    face: AvatarFace,
    alive: Boolean
) {
    val w = canvasSize.width
    val h = canvasSize.height
    val alpha = if (alive) 1f else 0.38f
    val outline = Color(0xFF090D1A).copy(alpha = alpha)

    // Drop shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(topLeft.x + w * 0.20f, topLeft.y + h * 0.86f),
        size = Size(w * 0.60f, h * 0.11f)
    )

    // Legs
    val legW = w * 0.16f
    val legH = h * 0.22f
    val legTop = topLeft.y + h * 0.68f
    val legColor = Color(0xFF1E293B).copy(alpha = alpha)
    drawRoundRect(legColor, Offset(topLeft.x + w * 0.31f, legTop), Size(legW, legH), CornerRadius(w * 0.04f))
    drawRoundRect(legColor, Offset(topLeft.x + w * 0.53f, legTop), Size(legW, legH), CornerRadius(w * 0.04f))

    // Left & Right Arms
    val armW = w * 0.13f
    val armH = h * 0.28f
    val armTop = topLeft.y + h * 0.41f
    drawRoundRect(bodyColor.copy(alpha = alpha), Offset(topLeft.x + w * 0.16f, armTop), Size(armW, armH), CornerRadius(w * 0.05f))
    drawRoundRect(bodyColor.copy(alpha = alpha), Offset(topLeft.x + w * 0.71f, armTop), Size(armW, armH), CornerRadius(w * 0.05f))

    // Torso (Shirt)
    val torsoLeft = topLeft.x + w * 0.30f
    val torsoTop = topLeft.y + h * 0.40f
    val torsoW = w * 0.40f
    val torsoH = h * 0.30f
    drawRoundRect(
        color = shirtColor.copy(alpha = alpha),
        topLeft = Offset(torsoLeft, torsoTop),
        size = Size(torsoW, torsoH),
        cornerRadius = CornerRadius(w * 0.06f)
    )
    // Highlight stripe on torso for 3D voxel look
    drawRoundRect(
        color = Color.White.copy(alpha = 0.16f * alpha),
        topLeft = Offset(torsoLeft + w * 0.03f, torsoTop + h * 0.02f),
        size = Size(torsoW * 0.35f, torsoH * 0.8f),
        cornerRadius = CornerRadius(w * 0.04f)
    )

    // Blocky Head
    val headW = w * 0.38f
    val headH = h * 0.28f
    val headLeft = topLeft.x + w * 0.31f
    val headTop = topLeft.y + h * 0.14f
    drawRoundRect(
        color = bodyColor.copy(alpha = alpha),
        topLeft = Offset(headLeft, headTop),
        size = Size(headW, headH),
        cornerRadius = CornerRadius(w * 0.08f)
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(headLeft, headTop),
        size = Size(headW, headH),
        cornerRadius = CornerRadius(w * 0.08f),
        style = Stroke(width = (w * 0.025f).coerceAtLeast(1.5f))
    )

    // Face
    val eyeY = headTop + headH * 0.44f
    val leftEyeX = headLeft + headW * 0.30f
    val rightEyeX = headLeft + headW * 0.70f
    val eyeR = w * 0.03f
    if (!alive) {
        // X eyes when eliminated
        val d = eyeR * 1.1f
        drawLine(outline, Offset(leftEyeX - d, eyeY - d), Offset(leftEyeX + d, eyeY + d), strokeWidth = 2.5f)
        drawLine(outline, Offset(leftEyeX + d, eyeY - d), Offset(leftEyeX - d, eyeY + d), strokeWidth = 2.5f)
        drawLine(outline, Offset(rightEyeX - d, eyeY - d), Offset(rightEyeX + d, eyeY + d), strokeWidth = 2.5f)
        drawLine(outline, Offset(rightEyeX + d, eyeY - d), Offset(rightEyeX - d, eyeY + d), strokeWidth = 2.5f)
    } else {
        when (face) {
            AvatarFace.COOL -> {
                val glassColor = Color(0xFF0F172A)
                drawRoundRect(glassColor, Offset(headLeft + headW * 0.14f, eyeY - eyeR * 1.4f), Size(headW * 0.30f, eyeR * 2.5f), CornerRadius(3f))
                drawRoundRect(glassColor, Offset(headLeft + headW * 0.56f, eyeY - eyeR * 1.4f), Size(headW * 0.30f, eyeR * 2.5f), CornerRadius(3f))
                drawLine(glassColor, Offset(headLeft + headW * 0.44f, eyeY - eyeR * 0.4f), Offset(headLeft + headW * 0.56f, eyeY - eyeR * 0.4f), strokeWidth = 2.5f)
            }
            AvatarFace.WINK -> {
                drawCircle(outline, eyeR, Offset(leftEyeX, eyeY))
                drawLine(outline, Offset(rightEyeX - eyeR, eyeY), Offset(rightEyeX + eyeR, eyeY), strokeWidth = 2.5f, cap = StrokeCap.Round)
            }
            AvatarFace.MYSTERY -> {
                drawCircle(Color(0xFFEF4444), eyeR * 1.05f, Offset(leftEyeX, eyeY))
                drawCircle(Color(0xFFEF4444), eyeR * 1.05f, Offset(rightEyeX, eyeY))
            }
            AvatarFace.HAPPY -> {
                drawCircle(outline, eyeR, Offset(leftEyeX, eyeY))
                drawCircle(outline, eyeR, Offset(rightEyeX, eyeY))
            }
        }
        // Smile
        drawArc(
            color = outline,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(headLeft + headW * 0.34f, headTop + headH * 0.54f),
            size = Size(headW * 0.32f, headH * 0.24f),
            style = Stroke(width = (w * 0.025f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
        )
    }

    // Hats
    when (hat) {
        AvatarHat.CROWN -> {
            val crownPath = Path().apply {
                moveTo(headLeft + headW * 0.15f, headTop + 1f)
                lineTo(headLeft + headW * 0.15f, headTop - h * 0.10f)
                lineTo(headLeft + headW * 0.35f, headTop - h * 0.04f)
                lineTo(headLeft + headW * 0.50f, headTop - h * 0.12f)
                lineTo(headLeft + headW * 0.65f, headTop - h * 0.04f)
                lineTo(headLeft + headW * 0.85f, headTop - h * 0.10f)
                lineTo(headLeft + headW * 0.85f, headTop + 1f)
                close()
            }
            drawPath(crownPath, Color(0xFFFFD166).copy(alpha = alpha))
        }
        AvatarHat.CAP -> {
            drawRoundRect(
                Color(0xFFEF4444).copy(alpha = alpha),
                Offset(headLeft - w * 0.02f, headTop - h * 0.05f),
                Size(headW + w * 0.12f, h * 0.09f),
                CornerRadius(6f)
            )
        }
        AvatarHat.WIZARD -> {
            val wiz = Path().apply {
                moveTo(headLeft - w * 0.04f, headTop + 1f)
                lineTo(headLeft + headW * 0.50f, headTop - h * 0.16f)
                lineTo(headLeft + headW + w * 0.04f, headTop + 1f)
                close()
            }
            drawPath(wiz, Color(0xFF7C3AED).copy(alpha = alpha))
        }
        AvatarHat.CAT_EARS -> {
            val leftEar = Path().apply {
                moveTo(headLeft + headW * 0.12f, headTop + 2f)
                lineTo(headLeft + headW * 0.24f, headTop - h * 0.10f)
                lineTo(headLeft + headW * 0.38f, headTop + 2f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(headLeft + headW * 0.62f, headTop + 2f)
                lineTo(headLeft + headW * 0.76f, headTop - h * 0.10f)
                lineTo(headLeft + headW * 0.88f, headTop + 2f)
                close()
            }
            drawPath(leftEar, Color(0xFFF472B6).copy(alpha = alpha))
            drawPath(rightEar, Color(0xFFF472B6).copy(alpha = alpha))
        }
        AvatarHat.HEADSET -> {
            drawArc(
                color = Color(0xFF00E5FF).copy(alpha = alpha),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(headLeft - w * 0.04f, headTop - h * 0.06f),
                size = Size(headW + w * 0.08f, headH * 0.75f),
                style = Stroke(width = (w * 0.05f).coerceAtLeast(2.5f), cap = StrokeCap.Round)
            )
            drawCircle(Color(0xFF00E5FF).copy(alpha = alpha), w * 0.055f, Offset(headLeft - w * 0.02f, headTop + headH * 0.45f))
            drawCircle(Color(0xFF00E5FF).copy(alpha = alpha), w * 0.055f, Offset(headLeft + headW + w * 0.02f, headTop + headH * 0.45f))
        }
        AvatarHat.NONE -> Unit
    }
}

fun DrawScope.drawMeepPet(
    center: Offset,
    radius: Float,
    color: Color,
    accessory: MeepAccessory = MeepAccessory.NONE
) {
    drawCircle(color = color, radius = radius, center = center)
    drawCircle(color = Color.White.copy(alpha = 0.28f), radius = radius * 0.35f, center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f))
    // Eyes
    drawCircle(Color(0xFF0F172A), radius * 0.16f, Offset(center.x - radius * 0.32f, center.y - radius * 0.10f))
    drawCircle(Color(0xFF0F172A), radius * 0.16f, Offset(center.x + radius * 0.32f, center.y - radius * 0.10f))
    // Blush
    drawCircle(Color(0xFFFF6B9D).copy(alpha = 0.6f), radius * 0.14f, Offset(center.x - radius * 0.50f, center.y + radius * 0.15f))
    drawCircle(Color(0xFFFF6B9D).copy(alpha = 0.6f), radius * 0.14f, Offset(center.x + radius * 0.50f, center.y + radius * 0.15f))

    when (accessory) {
        MeepAccessory.HALO -> {
            drawOval(
                color = Color(0xFFFFD166),
                topLeft = Offset(center.x - radius * 0.6f, center.y - radius * 1.45f),
                size = Size(radius * 1.2f, radius * 0.38f),
                style = Stroke(width = 2.5f)
            )
        }
        MeepAccessory.BOW -> {
            drawCircle(Color(0xFFFF477E), radius * 0.25f, Offset(center.x - radius * 0.25f, center.y - radius * 0.9f))
            drawCircle(Color(0xFFFF477E), radius * 0.25f, Offset(center.x + radius * 0.25f, center.y - radius * 0.9f))
        }
        MeepAccessory.STAR -> {
            drawCircle(Color(0xFFFFD166), radius * 0.28f, Offset(center.x, center.y - radius * 1.15f))
        }
        MeepAccessory.SHADES -> {
            drawRect(Color(0xFF0F172A), Offset(center.x - radius * 0.65f, center.y - radius * 0.25f), Size(radius * 1.3f, radius * 0.3f))
        }
        MeepAccessory.NONE -> Unit
    }
}
