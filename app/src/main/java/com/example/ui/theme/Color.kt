package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// MIT Sir's Anadkat Academy — Strict 3-Color Logo Palette
// Base colors sampled directly from ic_academy_mark.png:
//   1. Deep Petrol Teal : #0C3540
//   2. Olive Lime Green : #98B22D
//   3. Pure White       : #FFFFFF
// All supporting shades/tints below are strictly linear mixes of these 3 colors only.

val AcademyNavy = Color(0xFF0C3540)           // Primary Deep Petrol Teal (exact logo color)
val AcademyNavyDeep = Color(0xFF072128)       // Deepened Petrol Teal (hero gradient / dark canvas)
val AcademyNavyElevated = Color(0xFF144450)   // Teal + 5% White (elevated dark surface)
val AcademyNavyLight = Color(0xFF2E515B)      // Teal + 14% White (hairline highlight dark)

val AcademicAmber = Color(0xFF6E841A)         // Accessible Olive Green on light surfaces (Olive + Teal)
val AcademicAmberBright = Color(0xFF98B22D)   // Exact Logo Olive Lime Green (active highlights / FAB)
val AcademicAmberSoft = Color(0xFFF1F5E3)     // White + 12% Olive tint container
val AcademicAmberDark = Color(0xFF4F6211)     // Deep Olive text (Olive + Teal)

val ScholarIvory = Color(0xFFF5F7F7)          // White + 4% Teal airy canvas
val ScholarSurfaceWhite = Color(0xFFFFFFFF)   // Pure White (exact logo color)
val ScholarSurfaceMuted = Color(0xFFEDF1F2)   // White + 7% Teal muted surface
val ScholarBorder = Color(0xFFD5DFE1)         // White + 17% Teal crisp hairline border

val InkPrimary = Color(0xFF0C3540)            // Deep Petrol Teal primary ink
val InkSecondary = Color(0xFF47656E)          // Teal @ 72% over White
val InkMuted = Color(0xFF6D868C)              // Teal @ 56% over White

// Dark Theme Surfaces (Deep Petrol Teal Studio — strictly Teal + Olive + White)
val MidnightCanvas = Color(0xFF072128)        // Deepened Petrol Teal canvas
val MidnightCard = Color(0xFF0C3540)          // Exact Logo Deep Petrol Teal card
val MidnightCardHigh = Color(0xFF144450)      // Teal + 5% White raised card
val MidnightBorder = Color(0xFF264C56)        // Teal + 11% White hairline border
val MidnightInk = Color(0xFFFFFFFF)           // Pure White primary ink
val MidnightInkSecondary = Color(0xFFC2CFD2)  // White @ 76% over Teal

// Status Semantics — Strictly Derived from Teal (#0C3540), Olive (#98B22D) & White (#FFFFFF)
// Success / Paid / Present / Solved -> Olive Lime Green family
val ScholarEmerald = Color(0xFF566B12)        // Accessible Deep Olive
val ScholarEmeraldContainer = Color(0xFFF1F5E3)
val ScholarEmeraldDark = Color(0xFF98B22D)    // Exact Logo Olive
val ScholarEmeraldDarkContainer = Color(0xFF254C3D)

// Warning / Pending / Late -> Harmonized Olive-Teal Blend (same blend seen on logo edges)
val ScholarWarning = Color(0xFF4C6B32)        // Mid Olive-Teal blend
val ScholarWarningContainer = Color(0xFFECEFE5)
val ScholarWarningDark = Color(0xFFB5C868)    // Soft Light Olive (Olive + 28% White)
val ScholarWarningDarkContainer = Color(0xFF1D443E)

// Error / Absent / Due -> High-contrast Solid Deep Petrol Teal (no red!)
val ScholarCrimson = Color(0xFF0C3540)
val ScholarCrimsonContainer = Color(0xFFDCE4E6)
val ScholarCrimsonDark = Color(0xFFFFFFFF)
val ScholarCrimsonDarkContainer = Color(0xFF264C56)

// Info / Active / Primary Signal -> Deep Petrol Teal family
val ScholarIndigo = Color(0xFF0C3540)
val ScholarIndigoContainer = Color(0xFFE6ECEE)
