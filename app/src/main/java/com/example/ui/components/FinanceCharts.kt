package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.util.AppLanguage
import com.example.util.CurrencyFormatter
import com.example.util.Strings

/**
 * Lightweight animated Income vs Expense comparison chart driven strictly by real DB totals.
 */
@Composable
fun IncomeExpenseChartCard(
    income: Double,
    expense: Double,
    language: AppLanguage,
    title: String = Strings.incomeVsExpense(language),
    hideValues: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BN
    val maxVal = maxOf(income, expense, 1.0)
    val totalVal = (income + expense).coerceAtLeast(0.0)
    val targetIncomeRatio = if (income > 0) (income / maxVal).toFloat().coerceIn(0.03f, 1f) else 0f
    val targetExpenseRatio = if (expense > 0) (expense / maxVal).toFloat().coerceIn(0.03f, 1f) else 0f
    val savingsRate = if (income > 0) (((income - expense) / income) * 100).toInt() else 0

    val incomeFraction by animateFloatAsState(
        targetValue = targetIncomeRatio,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "income_bar"
    )
    val expenseFraction by animateFloatAsState(
        targetValue = targetExpenseRatio,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "expense_bar"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (income > 0 && !hideValues) {
                    val rateLabel = if (savingsRate >= 0) {
                        if (isBn) "${CurrencyFormatter.toBengaliDigits(savingsRate.toString())}% সঞ্চয়"
                        else "$savingsRate% saved"
                    } else {
                        if (isBn) "ঘাটতি" else "Deficit"
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (savingsRate >= 0) primaryColor.copy(alpha = 0.12f)
                                else ExpenseRed.copy(alpha = 0.12f)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = rateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (savingsRate >= 0) primaryColor else ExpenseRed
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Income Bar Row
            AnimatedMetricBar(
                label = Strings.income(language),
                amountText = if (hideValues) "৳ ••••" else CurrencyFormatter.formatCompact(income, isBn),
                sharePercent = if (totalVal > 0) ((income / totalVal) * 100).toInt() else 0,
                fraction = incomeFraction,
                barColor = IncomeGreen,
                trackColor = trackColor,
                isBn = isBn
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Expense Bar Row
            AnimatedMetricBar(
                label = Strings.expense(language),
                amountText = if (hideValues) "৳ ••••" else CurrencyFormatter.formatCompact(expense, isBn),
                sharePercent = if (totalVal > 0) ((expense / totalVal) * 100).toInt() else 0,
                fraction = expenseFraction,
                barColor = ExpenseRed,
                trackColor = trackColor,
                isBn = isBn
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Split proportion strip
            val splitIncome = if (totalVal > 0) (income / totalVal).toFloat().coerceIn(0f, 1f) else 0.5f
            val animatedSplit by animateFloatAsState(
                targetValue = splitIncome,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                label = "split_ratio"
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            ) {
                if (totalVal <= 0.0) {
                    drawRoundRect(
                        color = trackColor,
                        size = size,
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                } else {
                    val gap = 4.dp.toPx()
                    val incW = (size.width * animatedSplit).coerceIn(0f, size.width)
                    if (incW > 0f) {
                        drawRoundRect(
                            color = IncomeGreen,
                            topLeft = Offset.Zero,
                            size = Size((incW - gap / 2f).coerceAtLeast(0f), size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                    val expStart = (incW + gap / 2f).coerceAtMost(size.width)
                    val expW = (size.width - expStart).coerceAtLeast(0f)
                    if (expW > 0f) {
                        drawRoundRect(
                            color = ExpenseRed,
                            topLeft = Offset(expStart, 0f),
                            size = Size(expW, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = IncomeGreen, label = Strings.income(language))
                LegendDot(color = ExpenseRed, label = Strings.expense(language))
            }
        }
    }
}

@Composable
private fun AnimatedMetricBar(
    label: String,
    amountText: String,
    sharePercent: Int,
    fraction: Float,
    barColor: Color,
    trackColor: Color,
    isBn: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                if (sharePercent > 0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    val pctText = if (isBn) "${CurrencyFormatter.toBengaliDigits(sharePercent.toString())}%" else "$sharePercent%"
                    Text(
                        text = "($pctText)",
                        style = MaterialTheme.typography.labelSmall,
                        color = barColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                size = size,
                cornerRadius = radius
            )
            if (fraction > 0f) {
                drawRoundRect(
                    color = barColor,
                    size = Size(size.width * fraction, size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
