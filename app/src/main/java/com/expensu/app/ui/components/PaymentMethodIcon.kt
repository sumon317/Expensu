package com.expensu.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.expensu.app.util.CurrencyFormatter

/**
 * Compact glyph for a payment method. UPI renders as a small wordmark, cash renders the
 * active currency's symbol (₹, $, € …), and the rest use matching Material icons.
 */
@Composable
fun PaymentMethodIcon(
    method: String,
    currencyCode: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    when (method.trim().lowercase()) {
        "upi" -> Text(
            text = "UPI",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = tint,
            maxLines = 1,
            modifier = modifier
        )
        "cash" -> Text(
            text = CurrencyFormatter.symbolFor(currencyCode),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = tint,
            maxLines = 1,
            modifier = modifier
        )
        "card", "credit card" -> MethodIcon(Icons.Rounded.CreditCard, tint, modifier)
        "bank" -> MethodIcon(Icons.Rounded.AccountBalance, tint, modifier)
        "wallet" -> MethodIcon(Icons.Rounded.AccountBalanceWallet, tint, modifier)
        "auto" -> MethodIcon(Icons.Rounded.Autorenew, tint, modifier)
        "group split", "split" -> MethodIcon(Icons.Rounded.Group, tint, modifier)
        else -> MethodIcon(Icons.Rounded.Payments, tint, modifier)
    }
}

@Composable
private fun MethodIcon(icon: ImageVector, tint: Color, modifier: Modifier) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(14.dp)
    )
}

/** Small pill used for secondary metadata (Split, receipt attached, …). */
@Composable
fun MetaBadge(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = color.copy(alpha = 0.13f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(10.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = color,
                maxLines = 1
            )
        }
    }
}
