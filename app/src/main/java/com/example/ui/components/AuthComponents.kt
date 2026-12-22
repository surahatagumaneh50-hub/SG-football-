package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.PasswordStrengthEvaluation
import com.example.data.remote.PasswordStrengthLevel
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary

/**
 * Crisp 4-color Google "G" emblem rendered natively on Canvas (no external asset needed).
 */
@Composable
fun GoogleLogoMark(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val strokeWidth = this.size.minDimension * 0.21f
        val inset = strokeWidth / 2f
        val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        // Red top-left arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 76f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 40f,
            sweepAngle = 102f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Blue right arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -10f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Blue horizontal crossbar
        drawRect(
            color = Color(0xFF4285F4),
            topLeft = Offset(this.size.width * 0.50f, this.size.height * 0.415f),
            size = Size(this.size.width * 0.46f, strokeWidth * 0.92f)
        )
    }
}

@Composable
fun GoogleContinueButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = Color(0xFF111722),
            disabledContainerColor = Color.White.copy(alpha = 0.65f),
            disabledContentColor = Color(0xFF111722).copy(alpha = 0.65f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("google_sign_in_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color(0xFF111722),
                strokeWidth = 2.2.dp
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Connecting to Google…",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
        } else {
            GoogleLogoMark(size = 20.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
fun AuthStatusBanner(
    message: String,
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (isError) SgLiveRed else SgSuccessGreen
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = SgTextMain
            )
        }
    }
}

@Composable
fun SgAuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    errorText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    testTag: String = ""
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text(placeholder, color = SgTextSecondary.copy(alpha = 0.65f)) },
            leadingIcon = {
                Icon(leadingIcon, contentDescription = null, tint = SgSecondaryBlue, modifier = Modifier.size(20.dp))
            },
            trailingIcon = if (isPassword && onTogglePasswordVisibility != null) {
                {
                    IconButton(onClick = onTogglePasswordVisibility) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = SgTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else null,
            visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
            singleLine = true,
            isError = !errorText.isNullOrBlank(),
            keyboardOptions = KeyboardOptions(
                capitalization = if (keyboardType == KeyboardType.Email || isPassword) {
                    KeyboardCapitalization.None
                } else {
                    KeyboardCapitalization.Words
                },
                autoCorrectEnabled = keyboardType != KeyboardType.Email && !isPassword,
                keyboardType = keyboardType,
                imeAction = imeAction
            ),
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF0E141E),
                unfocusedContainerColor = Color(0xFF0E141E),
                focusedBorderColor = SgPrimaryBlue,
                unfocusedBorderColor = SgBorder,
                errorBorderColor = SgLiveRed,
                focusedTextColor = SgTextMain,
                unfocusedTextColor = SgTextMain,
                cursorColor = SgPrimaryBlue,
                focusedLabelColor = SgSecondaryBlue,
                unfocusedLabelColor = SgTextSecondary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .let { if (testTag.isNotBlank()) it.testTag(testTag) else it }
        )
        if (!errorText.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelSmall,
                color = SgLiveRed,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PasswordStrengthBar(
    evaluation: PasswordStrengthEvaluation,
    modifier: Modifier = Modifier
) {
    val activeColor by animateColorAsState(
        targetValue = Color(evaluation.level.colorHex),
        animationSpec = tween(220),
        label = "strength_color"
    )
    val animatedScore by animateFloatAsState(
        targetValue = evaluation.level.score,
        animationSpec = tween(240),
        label = "strength_score"
    )
    val filledSegments = when (evaluation.level) {
        PasswordStrengthLevel.EMPTY -> 0
        PasswordStrengthLevel.WEAK -> 1
        PasswordStrengthLevel.FAIR -> 2
        PasswordStrengthLevel.GOOD -> 3
        PasswordStrengthLevel.STRONG -> 4
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Password strength",
                style = MaterialTheme.typography.labelSmall,
                color = SgTextSecondary
            )
            Text(
                text = evaluation.level.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (evaluation.level == PasswordStrengthLevel.EMPTY) SgTextSecondary else activeColor
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(4) { idx ->
                val isFilled = idx < filledSegments && animatedScore > 0f
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(if (isFilled) activeColor else SgBorder)
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StrengthRulePill("8+ chars", evaluation.hasMinLength)
            StrengthRulePill("Uppercase", evaluation.hasUppercase)
            StrengthRulePill("Lowercase", evaluation.hasLowercase)
            StrengthRulePill("Number", evaluation.hasDigit)
            StrengthRulePill("Symbol", evaluation.hasSpecial)
        }
    }
}

@Composable
private fun StrengthRulePill(label: String, met: Boolean) {
    val color = if (met) SgSuccessGreen else SgTextSecondary.copy(alpha = 0.7f)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = color
        )
    }
}

@Composable
fun TermsAndConditionsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SgCard,
        titleContentColor = SgTextMain,
        textContentColor = SgTextSecondary,
        title = {
            Text(
                "SG Football Terms & Privacy",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "• Your password is managed strictly by Firebase Authentication and is never stored in our database.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SgTextMain
                )
                Text(
                    "• We store your display name, email, authentication provider, verification status, and preferences so you can manage tournaments, squads, and notifications across devices.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "• Every registered account begins as a Normal User and can upgrade to a Tournament Creator at any time without creating a second login.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "• Keep match results, lineups, and tournament content accurate and respectful.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = SgPrimaryBlue, contentColor = SgBgMain)
            ) { Text("Close") }
        }
    )
}

@Composable
fun AuthDivider(label: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.weight(1f).height(1.dp).background(SgBorder))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = SgTextSecondary
        )
        Box(Modifier.weight(1f).height(1.dp).background(SgBorder))
    }
}
