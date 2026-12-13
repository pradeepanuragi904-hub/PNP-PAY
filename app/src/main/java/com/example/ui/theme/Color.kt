package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// PNP Pay Official Red + Black + White Premium Theme Palette
val RedPrimary = Color(0xFFFF0000)         // Primary Red
val RedPremium = Color(0xFFE60026)         // Premium Red
val RedDark = Color(0xFF99001A)            // Dark Red
val RedBright = Color(0xFFFF3333)          // Bright Red
val RedGradStart = Color(0xFFFF3333)       // Red Gradient Start
val RedGradEnd = Color(0xFF990000)         // Red Gradient End
val BlackPremium = Color(0xFF080808)       // Premium Black
val BlackCard = Color(0xFF171717)          // Card Black
val WhiteBackground = Color(0xFFFFFFFF)    // White Background
val LightRedBackground = Color(0xFFFFF0F2) // Light Red Background
val LightPink = Color(0xFFFFE1E6)          // Light Pink
val RedBorder = Color(0xFFFF4D5A)          // Red Border
val PrimaryTextDark = Color(0xFF171717)    // Primary Text
val SecondaryTextGray = Color(0xFF666666)  // Secondary Text
val WhiteText = Color(0xFFFFFFFF)          // White Text

// Semantic Theme Tokens (names preserved for compatibility across existing screens)
val PnpBackground = WhiteBackground
val PnpBackgroundSecondary = LightRedBackground
val PnpCardWhite = WhiteBackground
val PnpCardInset = LightRedBackground

val PnpGreen = RedPremium                  // Primary Red CTA & accents
val PnpGreenDark = RedDark                 // Dark Red for gradients & deep contrast labels
val PnpGreenDeep = BlackPremium            // Premium Black for high-contrast surfaces/text
val PnpGreenLight = LightPink              // Light Pink highlight
val PnpGreenSoft = LightRedBackground      // Soft Light Red card/badge surface
val PnpGreenBorder = RedBorder             // Red Border

val PnpTextPrimary = PrimaryTextDark       // #171717
val PnpTextSecondary = SecondaryTextGray   // #666666
val PnpWhite = WhiteText                   // #FFFFFF

// Transaction Status Colors (preserved semantic distinction): SUCCESS = GREEN, PENDING = ORANGE, FAILED = RED
val PnpSuccess = Color(0xFF16A34A)
val PnpSuccessBg = Color(0xFFDCFCE7)
val PnpPending = Color(0xFFEA580C)
val PnpPendingBg = Color(0xFFFFEDD5)
val PnpError = Color(0xFFDC2626)
val PnpErrorBg = Color(0xFFFEE2E2)

// Extended Theme Palette Tokens
val TurqBackground = WhiteBackground
val TurqBackgroundSecondary = LightRedBackground
val TurqCardWhite = WhiteBackground
val TurqCardInset = LightRedBackground
val TurqCardShadow = RedPrimary            // Subtle Red card shadow

val TurqHeaderStart = BlackPremium         // Header: Premium Black (#080808)
val TurqHeaderEnd = RedDark                // Header: Dark Red (#99001A)
val TurqWalletStart = RedGradStart         // Wallet/Card/Button: Red Gradient Start (#FF3333)
val TurqWalletEnd = RedGradEnd             // Wallet/Card/Button: Red Gradient End (#990000)

val TurqBannerCyan = RedBright             // Banner: Bright Red (#FF3333)
val TurqBannerMid = RedPremium             // Banner: Premium Red (#E60026)
val TurqBannerTeal = RedDark               // Banner: Dark Red (#99001A)

val TurqPrimary = RedPremium               // Primary Buttons & Active Nav Icons (#E60026)
val TurqIcon = RedPremium                  // Icons (#E60026)
val TurqDeep = RedDark                     // Deep Red for subtle contrast (#99001A)
val TurqLight = LightPink                  // Light Pink pill/bar highlight (#FFE1E6)
val TurqSoft = LightRedBackground          // Soft Light Red badge/container surface (#FFF0F2)
val TurqBorder = RedBorder                 // Red border (#FF4D5A)

val TurqTextPrimary = PrimaryTextDark      // Main Text (#171717)
val TurqTextSecondary = SecondaryTextGray  // Secondary Text (#666666)

val TurqSuccess = Color(0xFF16A34A)
val TurqSuccessBg = Color(0xFFDCFCE7)
val TurqPending = Color(0xFFEA580C)
val TurqPendingBg = Color(0xFFFFEDD5)
