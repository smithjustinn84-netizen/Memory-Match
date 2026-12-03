#!/usr/bin/env swift

import CoreGraphics
import CoreText
import Foundation
import ImageIO
import UniformTypeIdentifiers

// MARK: - CLI & Paths

let fileManager = FileManager.default
let repoRoot = URL(fileURLWithPath: fileManager.currentDirectoryPath)
let fontURL = repoRoot.appendingPathComponent("sharedUI/src/commonMain/composeResources/font/fraunces_bold.ttf")

var previewOutputDir: URL? = nil
let args = CommandLine.arguments
if let idx = args.firstIndex(of: "--preview-dir"), idx + 1 < args.count {
    previewOutputDir = URL(fileURLWithPath: args[idx + 1])
}

// MARK: - Color Helpers (Card Room Palette from Color.kt)

struct RGBA {
    let r: CGFloat
    let g: CGFloat
    let b: CGFloat
    let a: CGFloat

    init(hex: UInt32, alpha: CGFloat = 1.0) {
        self.r = CGFloat((hex >> 16) & 0xFF) / 255.0
        self.g = CGFloat((hex >> 8) & 0xFF) / 255.0
        self.b = CGFloat(hex & 0xFF) / 255.0
        self.a = alpha
    }

    var cgColor: CGColor {
        CGColor(colorSpace: CGColorSpace(name: CGColorSpace.sRGB)!, components: [r, g, b, a])!
    }
}

enum Palette {
    // Light / Default Card Room Editorial
    static let feltCenter = RGBA(hex: 0x166A52)
    static let feltMid = RGBA(hex: 0x0B3B2B)
    static let feltDark = RGBA(hex: 0x051F16)
    static let brassGold = RGBA(hex: 0xE3B95B)
    static let brassBright = RGBA(hex: 0xF5D98E)
    static let brassDeep = RGBA(hex: 0xB58A2E)
    static let cardTop = RGBA(hex: 0xFAF5E8)
    static let cardBottom = RGBA(hex: 0xEAE0CB)
    static let cardBackTop = RGBA(hex: 0xF3ECDC)
    static let cardBackBottom = RGBA(hex: 0xE0D4BC)
    static let cardBorder = RGBA(hex: 0xD2C1A0)
    static let cardInnerHighlight = RGBA(hex: 0xFFFFFF, alpha: 0.65)
    static let crimsonTop = RGBA(hex: 0xCC3340)
    static let crimsonBottom = RGBA(hex: 0x9C1F2A)
    static let inkTop = RGBA(hex: 0x262622)
    static let inkBottom = RGBA(hex: 0x11110E)

    // iOS Dark Mode
    static let darkBgCenter = RGBA(hex: 0x103327)
    static let darkBgMid = RGBA(hex: 0x071A14)
    static let darkBgEdge = RGBA(hex: 0x030B08)
    static let darkCardTop = RGBA(hex: 0x222926)
    static let darkCardBottom = RGBA(hex: 0x141917)
    static let darkCardBackTop = RGBA(hex: 0x1B211F)
    static let darkCardBackBottom = RGBA(hex: 0x101413)
    static let darkCrimsonTop = RGBA(hex: 0xF0525F)
    static let darkCrimsonBottom = RGBA(hex: 0xC42B39)
    static let darkGoldTop = RGBA(hex: 0xF6D98E)
    static let darkGoldBottom = RGBA(hex: 0xCFA042)

    // iOS Tinted Mode (Pure Grayscale / Luminance per Apple HIG)
    static let tintBgCenter = RGBA(hex: 0x2A2A2D)
    static let tintBgEdge = RGBA(hex: 0x0D0D0F)
    static let tintCardTop = RGBA(hex: 0xF5F5F5)
    static let tintCardBottom = RGBA(hex: 0xDCDCDC)
    static let tintCardBackTop = RGBA(hex: 0xC6C6C6)
    static let tintCardBackBottom = RGBA(hex: 0xA8A8A8)
    static let tintPipTop = RGBA(hex: 0x222222)
    static let tintPipBottom = RGBA(hex: 0x111111)
    static let tintSparkle = RGBA(hex: 0xFFFFFF)
}

enum IconTheme {
    case light
    case dark
    case tinted
}

// MARK: - Font Loading (Bundled Fraunces Bold)

func loadFrauncesFont(size: CGFloat) -> CTFont {
    guard let data = try? Data(contentsOf: fontURL),
          let provider = CGDataProvider(data: data as CFData),
          let cgFont = CGFont(provider) else {
        fatalError("Failed to load bundled Fraunces font at \(fontURL.path)")
    }
    return CTFontCreateWithGraphicsFont(cgFont, size, nil, nil)
}

func createGlyphPath(character: Character, font: CTFont) -> CGPath {
    var chars = Array(String(character).utf16)
    var glyphs = [CGGlyph](repeating: 0, count: chars.count)
    CTFontGetGlyphsForCharacters(font, &chars, &glyphs, chars.count)
    guard let path = CTFontCreatePathForGlyph(font, glyphs[0], nil) else {
        fatalError("Failed to create glyph path for '\(character)'")
    }
    return path
}

// MARK: - Canonical Suit Paths (Exact Curves from SuitPip.kt, 100x100 viewport)

func createHeartPath() -> CGPath {
    let p = CGMutablePath()
    p.move(to: CGPoint(x: 50, y: 96))
    p.addCurve(to: CGPoint(x: 2, y: 31), control1: CGPoint(x: 22, y: 72), control2: CGPoint(x: 2, y: 54))
    p.addCurve(to: CGPoint(x: 27, y: 5), control1: CGPoint(x: 2, y: 15), control2: CGPoint(x: 14, y: 5))
    p.addCurve(to: CGPoint(x: 50, y: 21), control1: CGPoint(x: 37, y: 5), control2: CGPoint(x: 46, y: 11))
    p.addCurve(to: CGPoint(x: 73, y: 5), control1: CGPoint(x: 54, y: 11), control2: CGPoint(x: 63, y: 5))
    p.addCurve(to: CGPoint(x: 98, y: 31), control1: CGPoint(x: 86, y: 5), control2: CGPoint(x: 98, y: 15))
    p.addCurve(to: CGPoint(x: 50, y: 96), control1: CGPoint(x: 98, y: 54), control2: CGPoint(x: 78, y: 72))
    p.closeSubpath()
    return p
}

func createSpadePath() -> CGPath {
    let p = CGMutablePath()
    p.move(to: CGPoint(x: 50, y: 3))
    p.addCurve(to: CGPoint(x: 95, y: 65), control1: CGPoint(x: 58, y: 22), control2: CGPoint(x: 95, y: 42))
    p.addCurve(to: CGPoint(x: 74, y: 86), control1: CGPoint(x: 95, y: 78), control2: CGPoint(x: 85, y: 86))
    p.addCurve(to: CGPoint(x: 53.5, y: 75), control1: CGPoint(x: 65, y: 86), control2: CGPoint(x: 58, y: 82))
    p.addCurve(to: CGPoint(x: 67, y: 97), control1: CGPoint(x: 54.5, y: 85), control2: CGPoint(x: 59, y: 93))
    p.addLine(to: CGPoint(x: 33, y: 97))
    p.addCurve(to: CGPoint(x: 46.5, y: 75), control1: CGPoint(x: 41, y: 93), control2: CGPoint(x: 45.5, y: 85))
    p.addCurve(to: CGPoint(x: 26, y: 86), control1: CGPoint(x: 42, y: 82), control2: CGPoint(x: 35, y: 86))
    p.addCurve(to: CGPoint(x: 5, y: 65), control1: CGPoint(x: 15, y: 86), control2: CGPoint(x: 5, y: 78))
    p.addCurve(to: CGPoint(x: 50, y: 3), control1: CGPoint(x: 5, y: 42), control2: CGPoint(x: 42, y: 22))
    p.closeSubpath()
    return p
}

func createSparklePath(radius: CGFloat) -> CGPath {
    let inner = radius * 0.22
    let p = CGMutablePath()
    p.move(to: CGPoint(x: 0, y: -radius))
    p.addQuadCurve(to: CGPoint(x: radius, y: 0), control: CGPoint(x: inner, y: -inner))
    p.addQuadCurve(to: CGPoint(x: 0, y: radius), control: CGPoint(x: inner, y: inner))
    p.addQuadCurve(to: CGPoint(x: -radius, y: 0), control: CGPoint(x: -inner, y: inner))
    p.addQuadCurve(to: CGPoint(x: 0, y: -radius), control: CGPoint(x: -inner, y: -inner))
    p.closeSubpath()
    return p
}

/// Apple-style smooth continuous rounded rect approximation
func createRoundedRectPath(rect: CGRect, radius: CGFloat) -> CGPath {
    CGPath(roundedRect: rect, cornerWidth: radius, cornerHeight: radius, transform: nil)
}

// MARK: - Drawing Primitives

let heartPath = createHeartPath()
let spadePath = createSpadePath()
let frauncesA = createGlyphPath(character: "A", font: loadFrauncesFont(size: 100))

func fillPathWithLinearGradient(
    ctx: CGContext,
    path: CGPath,
    topColor: CGColor,
    bottomColor: CGColor,
    start: CGPoint,
    end: CGPoint
) {
    ctx.saveGState()
    ctx.addPath(path)
    ctx.clip()
    let cs = CGColorSpace(name: CGColorSpace.sRGB)!
    if let grad = CGGradient(colorsSpace: cs, colors: [topColor, bottomColor] as CFArray, locations: [0, 1]) {
        ctx.drawLinearGradient(grad, start: start, end: end, options: [.drawsBeforeStartLocation, .drawsAfterEndLocation])
    }
    ctx.restoreGState()
}

func drawSuitPip(
    ctx: CGContext,
    path: CGPath,
    center: CGPoint,
    size: CGFloat,
    topColor: CGColor,
    bottomColor: CGColor
) {
    ctx.saveGState()
    ctx.translateBy(x: center.x - size / 2.0, y: center.y - size / 2.0)
    let s = size / 100.0
    ctx.scaleBy(x: s, y: s)
    fillPathWithLinearGradient(
        ctx: ctx,
        path: path,
        topColor: topColor,
        bottomColor: bottomColor,
        start: CGPoint(x: 50, y: 0),
        end: CGPoint(x: 50, y: 100)
    )
    ctx.restoreGState()
}

func drawFrauncesA(
    ctx: CGContext,
    center: CGPoint,
    height: CGFloat,
    topColor: CGColor,
    bottomColor: CGColor
) {
    let bbox = frauncesA.boundingBoxOfPath
    let scale = height / bbox.height
    ctx.saveGState()
    ctx.translateBy(x: center.x, y: center.y)
    // Flip Y locally because CoreText glyph paths are Y-up while our canvas is Y-down
    ctx.scaleBy(x: scale, y: -scale)
    ctx.translateBy(x: -bbox.midX, y: -bbox.midY)
    fillPathWithLinearGradient(
        ctx: ctx,
        path: frauncesA,
        topColor: topColor,
        bottomColor: bottomColor,
        start: CGPoint(x: bbox.midX, y: bbox.maxY),
        end: CGPoint(x: bbox.midX, y: bbox.minY)
    )
    ctx.restoreGState()
}

// MARK: - Felt Background Renderer

func drawFeltBackground(ctx: CGContext, size: CGFloat, theme: IconTheme, drawBrassFrame: Bool) {
    let cs = CGColorSpace(name: CGColorSpace.sRGB)!
    let center = CGPoint(x: size * 0.5, y: size * 0.44)

    switch theme {
    case .light:
        let colors = [Palette.feltCenter.cgColor, Palette.feltMid.cgColor, Palette.feltDark.cgColor] as CFArray
        if let grad = CGGradient(colorsSpace: cs, colors: colors, locations: [0.0, 0.54, 1.0]) {
            ctx.drawRadialGradient(
                grad,
                startCenter: center,
                startRadius: 0,
                endCenter: CGPoint(x: size * 0.5, y: size * 0.5),
                endRadius: size * 0.78,
                options: [.drawsBeforeStartLocation, .drawsAfterEndLocation]
            )
        }
        // Subtle warm brass ambient halo behind the cards
        let glowColors = [RGBA(hex: 0xE3B95B, alpha: 0.14).cgColor, RGBA(hex: 0xE3B95B, alpha: 0.0).cgColor] as CFArray
        if let glow = CGGradient(colorsSpace: cs, colors: glowColors, locations: [0.0, 1.0]) {
            ctx.drawRadialGradient(
                glow,
                startCenter: CGPoint(x: size * 0.5, y: size * 0.5),
                startRadius: 0,
                endCenter: CGPoint(x: size * 0.5, y: size * 0.5),
                endRadius: size * 0.46,
                options: []
            )
        }
        // Subtle warm spotlight sheen at top-center (replaces scanline banding)
        let spotColors = [RGBA(hex: 0x248A6D, alpha: 0.16).cgColor, RGBA(hex: 0x248A6D, alpha: 0.0).cgColor] as CFArray
        if let spot = CGGradient(colorsSpace: cs, colors: spotColors, locations: [0.0, 1.0]) {
            ctx.drawRadialGradient(
                spot,
                startCenter: CGPoint(x: size * 0.5, y: size * 0.22),
                startRadius: 0,
                endCenter: CGPoint(x: size * 0.5, y: size * 0.35),
                endRadius: size * 0.58,
                options: []
            )
        }

        if drawBrassFrame {
            let inset = size * 0.048
            let frameRect = CGRect(x: inset, y: inset, width: size - inset * 2, height: size - inset * 2)
            // Concentric corner radius matching iOS/macOS 22.37% squircle contour
            let framePath = createRoundedRectPath(rect: frameRect, radius: size * 0.176)
            ctx.saveGState()
            ctx.addPath(framePath)
            ctx.setStrokeColor(RGBA(hex: 0xE3B95B, alpha: 0.24).cgColor)
            ctx.setLineWidth(size * 0.0045)
            ctx.strokePath()
            ctx.restoreGState()
        }

    case .dark:
        let colors = [Palette.darkBgCenter.cgColor, Palette.darkBgMid.cgColor, Palette.darkBgEdge.cgColor] as CFArray
        if let grad = CGGradient(colorsSpace: cs, colors: colors, locations: [0.0, 0.52, 1.0]) {
            ctx.drawRadialGradient(
                grad,
                startCenter: center,
                startRadius: 0,
                endCenter: CGPoint(x: size * 0.5, y: size * 0.5),
                endRadius: size * 0.78,
                options: [.drawsBeforeStartLocation, .drawsAfterEndLocation]
            )
        }
        let glowColors = [RGBA(hex: 0xE3B95B, alpha: 0.16).cgColor, RGBA(hex: 0xE3B95B, alpha: 0.0).cgColor] as CFArray
        if let glow = CGGradient(colorsSpace: cs, colors: glowColors, locations: [0.0, 1.0]) {
            ctx.drawRadialGradient(
                glow,
                startCenter: CGPoint(x: size * 0.5, y: size * 0.5),
                startRadius: 0,
                endCenter: CGPoint(x: size * 0.5, y: size * 0.5),
                endRadius: size * 0.45,
                options: []
            )
        }
        if drawBrassFrame {
            let inset = size * 0.048
            let frameRect = CGRect(x: inset, y: inset, width: size - inset * 2, height: size - inset * 2)
            let framePath = createRoundedRectPath(rect: frameRect, radius: size * 0.176)
            ctx.saveGState()
            ctx.addPath(framePath)
            ctx.setStrokeColor(RGBA(hex: 0xE3B95B, alpha: 0.30).cgColor)
            ctx.setLineWidth(size * 0.005)
            ctx.strokePath()
            ctx.restoreGState()
        }

    case .tinted:
        let colors = [Palette.tintBgCenter.cgColor, Palette.tintBgEdge.cgColor] as CFArray
        if let grad = CGGradient(colorsSpace: cs, colors: colors, locations: [0.0, 1.0]) {
            ctx.drawRadialGradient(
                grad,
                startCenter: center,
                startRadius: 0,
                endCenter: CGPoint(x: size * 0.5, y: size * 0.5),
                endRadius: size * 0.75,
                options: [.drawsBeforeStartLocation, .drawsAfterEndLocation]
            )
        }
    }
}

// MARK: - Fanned Aces Foreground Renderer (1024 logical space)

func drawCardBase(
    ctx: CGContext,
    rect: CGRect,
    cornerRadius: CGFloat,
    isFront: Bool,
    theme: IconTheme
) {
    let cardPath = createRoundedRectPath(rect: rect, radius: cornerRadius)

    // Soft ambient shadow onto table
    ctx.saveGState()
    ctx.setShadow(
        offset: CGSize(width: 0, height: isFront ? -18 : -14),
        blur: isFront ? 34 : 26,
        color: RGBA(hex: 0x020A07, alpha: theme == .tinted ? 0.55 : 0.62).cgColor
    )
    ctx.addPath(cardPath)
    ctx.setFillColor(RGBA(hex: 0x000000, alpha: 1.0).cgColor)
    ctx.fillPath()
    ctx.restoreGState()

    // Card stock gradient fill
    let topColor: CGColor
    let bottomColor: CGColor
    switch theme {
    case .light:
        topColor = (isFront ? Palette.cardTop : Palette.cardBackTop).cgColor
        bottomColor = (isFront ? Palette.cardBottom : Palette.cardBackBottom).cgColor
    case .dark:
        topColor = (isFront ? Palette.darkCardTop : Palette.darkCardBackTop).cgColor
        bottomColor = (isFront ? Palette.darkCardBottom : Palette.darkCardBackBottom).cgColor
    case .tinted:
        topColor = (isFront ? Palette.tintCardTop : Palette.tintCardBackTop).cgColor
        bottomColor = (isFront ? Palette.tintCardBottom : Palette.tintCardBackBottom).cgColor
    }

    fillPathWithLinearGradient(
        ctx: ctx,
        path: cardPath,
        topColor: topColor,
        bottomColor: bottomColor,
        start: CGPoint(x: rect.minX, y: rect.minY),
        end: CGPoint(x: rect.maxX, y: rect.maxY)
    )

    // Subtle specular sheen across upper-left of card
    if theme != .tinted {
        ctx.saveGState()
        ctx.addPath(cardPath)
        ctx.clip()
        let sheenColor = theme == .light ? RGBA(hex: 0xFFFFFF, alpha: 0.28) : RGBA(hex: 0xE3B95B, alpha: 0.08)
        let cs = CGColorSpace(name: CGColorSpace.sRGB)!
        if let grad = CGGradient(
            colorsSpace: cs,
            colors: [sheenColor.cgColor, RGBA(hex: 0xFFFFFF, alpha: 0.0).cgColor] as CFArray,
            locations: [0, 1]
        ) {
            ctx.drawLinearGradient(
                grad,
                start: CGPoint(x: rect.minX, y: rect.minY),
                end: CGPoint(x: rect.maxX, y: rect.midY),
                options: []
            )
        }
        ctx.restoreGState()
    }

    // Crisp rim stroke
    ctx.saveGState()
    ctx.addPath(cardPath)
    switch theme {
    case .light:
        ctx.setStrokeColor(isFront ? Palette.cardBorder.cgColor : RGBA(hex: 0xC4B290, alpha: 0.9).cgColor)
        ctx.setLineWidth(isFront ? 4.5 : 4.0)
    case .dark:
        ctx.setStrokeColor(RGBA(hex: 0xE3B95B, alpha: isFront ? 0.78 : 0.45).cgColor)
        ctx.setLineWidth(isFront ? 6.0 : 4.5)
    case .tinted:
        ctx.setStrokeColor(RGBA(hex: 0xFFFFFF, alpha: isFront ? 0.9 : 0.45).cgColor)
        ctx.setLineWidth(4.0)
    }
    ctx.strokePath()
    ctx.restoreGState()

    // Delicate inner editorial card border line on light & dark cards
    if theme != .tinted {
        let innerRect = rect.insetBy(dx: 16, dy: 16)
        let innerPath = createRoundedRectPath(rect: innerRect, radius: max(cornerRadius - 12, 8))
        ctx.saveGState()
        ctx.addPath(innerPath)
        let innerStroke = theme == .light
            ? RGBA(hex: 0xB58A2E, alpha: isFront ? 0.22 : 0.14)
            : RGBA(hex: 0xE3B95B, alpha: isFront ? 0.18 : 0.10)
        ctx.setStrokeColor(innerStroke.cgColor)
        ctx.setLineWidth(2.0)
        ctx.strokePath()
        ctx.restoreGState()
    }
}

func drawFannedAces(ctx: CGContext, size: CGFloat, theme: IconTheme, contentScale: CGFloat) {
    let base: CGFloat = 1024.0
    let scale = (size / base) * contentScale

    ctx.saveGState()
    ctx.translateBy(x: size * 0.5, y: size * 0.5)
    ctx.scaleBy(x: scale, y: scale)
    ctx.translateBy(x: -base * 0.5, y: -base * 0.5)

    let cardW: CGFloat = 382
    let cardH: CGFloat = 542
    let cardR: CGFloat = 42
    let cardRect = CGRect(x: -cardW / 2, y: -cardH / 2, width: cardW, height: cardH)

    // Positions & angles tuned for optical balance
    let backCenter = CGPoint(x: 392, y: 492)
    let backAngle: CGFloat = -13.0 * .pi / 180.0
    let frontCenter = CGPoint(x: 616, y: 534)
    let frontAngle: CGFloat = 10.5 * .pi / 180.0

    // --- 1. Back-Left Card: Ace of Hearts ---
    ctx.saveGState()
    ctx.translateBy(x: backCenter.x, y: backCenter.y)
    ctx.rotate(by: backAngle)

    drawCardBase(ctx: ctx, rect: cardRect, cornerRadius: cardR, isFront: false, theme: theme)

    let heartTop: CGColor
    let heartBottom: CGColor
    switch theme {
    case .light:
        heartTop = Palette.crimsonTop.cgColor
        heartBottom = Palette.crimsonBottom.cgColor
    case .dark:
        heartTop = Palette.darkCrimsonTop.cgColor
        heartBottom = Palette.darkCrimsonBottom.cgColor
    case .tinted:
        heartTop = Palette.tintPipTop.cgColor
        heartBottom = Palette.tintPipBottom.cgColor
    }

    // Top-left index A + Heart
    drawFrauncesA(
        ctx: ctx,
        center: CGPoint(x: -cardW / 2 + 64, y: -cardH / 2 + 78),
        height: 76,
        topColor: heartTop,
        bottomColor: heartBottom
    )
    drawSuitPip(
        ctx: ctx,
        path: heartPath,
        center: CGPoint(x: -cardW / 2 + 64, y: -cardH / 2 + 150),
        size: 46,
        topColor: heartTop,
        bottomColor: heartBottom
    )

    // Center Heart pip (partially peeks out cleanly behind the Ace of Spades)
    drawSuitPip(
        ctx: ctx,
        path: heartPath,
        center: CGPoint(x: -16, y: 12),
        size: 184,
        topColor: heartTop,
        bottomColor: heartBottom
    )

    // Cast shadow from the front card onto the back card (clipped to back card!)
    ctx.saveGState()
    ctx.addPath(createRoundedRectPath(rect: cardRect, radius: cardR))
    ctx.clip()
    // Undo back card transform to draw front card's shadow silhouette in back-card space
    ctx.rotate(by: -backAngle)
    ctx.translateBy(x: frontCenter.x - backCenter.x, y: frontCenter.y - backCenter.y)
    ctx.rotate(by: frontAngle)
    ctx.setShadow(
        offset: CGSize(width: -16, height: -8),
        blur: 32,
        color: RGBA(hex: 0x040B08, alpha: 0.42).cgColor
    )
    ctx.addPath(createRoundedRectPath(rect: cardRect, radius: cardR))
    ctx.setFillColor(RGBA(hex: 0x000000, alpha: 1.0).cgColor)
    ctx.fillPath()
    ctx.restoreGState()

    ctx.restoreGState()

    // --- 2. Front-Right Card: Ace of Spades ---
    ctx.saveGState()
    ctx.translateBy(x: frontCenter.x, y: frontCenter.y)
    ctx.rotate(by: frontAngle)

    drawCardBase(ctx: ctx, rect: cardRect, cornerRadius: cardR, isFront: true, theme: theme)

    let spadeTop: CGColor
    let spadeBottom: CGColor
    switch theme {
    case .light:
        spadeTop = Palette.inkTop.cgColor
        spadeBottom = Palette.inkBottom.cgColor
    case .dark:
        spadeTop = Palette.darkGoldTop.cgColor
        spadeBottom = Palette.darkGoldBottom.cgColor
    case .tinted:
        spadeTop = Palette.tintPipTop.cgColor
        spadeBottom = Palette.tintPipBottom.cgColor
    }

    // Top-left index A + Spade
    drawFrauncesA(
        ctx: ctx,
        center: CGPoint(x: -cardW / 2 + 64, y: -cardH / 2 + 78),
        height: 76,
        topColor: spadeTop,
        bottomColor: spadeBottom
    )
    drawSuitPip(
        ctx: ctx,
        path: spadePath,
        center: CGPoint(x: -cardW / 2 + 64, y: -cardH / 2 + 150),
        size: 46,
        topColor: spadeTop,
        bottomColor: spadeBottom
    )

    // Bottom-right inverted index A + Spade
    ctx.saveGState()
    ctx.rotate(by: .pi)
    drawFrauncesA(
        ctx: ctx,
        center: CGPoint(x: -cardW / 2 + 64, y: -cardH / 2 + 78),
        height: 76,
        topColor: spadeTop,
        bottomColor: spadeBottom
    )
    drawSuitPip(
        ctx: ctx,
        path: spadePath,
        center: CGPoint(x: -cardW / 2 + 64, y: -cardH / 2 + 150),
        size: 46,
        topColor: spadeTop,
        bottomColor: spadeBottom
    )
    ctx.restoreGState()

    // Hero Center Spade Pip
    drawSuitPip(
        ctx: ctx,
        path: spadePath,
        center: CGPoint(x: 0, y: 2),
        size: 204,
        topColor: spadeTop,
        bottomColor: spadeBottom
    )

    // Subtle brass-gold center diamond jewel inside hero Spade on Light theme (Card Room touch)
    if theme == .light {
        ctx.saveGState()
        let jewel = CGMutablePath()
        jewel.move(to: CGPoint(x: 0, y: -12))
        jewel.addLine(to: CGPoint(x: 10, y: 2))
        jewel.addLine(to: CGPoint(x: 0, y: 16))
        jewel.addLine(to: CGPoint(x: -10, y: 2))
        jewel.closeSubpath()
        ctx.addPath(jewel)
        ctx.setFillColor(Palette.brassGold.cgColor)
        ctx.fillPath()
        ctx.restoreGState()
    }

    ctx.restoreGState()

    // --- 3. Card Room 4-Point Brass Sparkles (matching StartHeader) ---
    let sparkles: [(CGPoint, CGFloat, CGFloat)] = [
        (CGPoint(x: 186, y: 196), 34, 0.95),
        (CGPoint(x: 840, y: 248), 25, 0.85),
        (CGPoint(x: 212, y: 786), 20, 0.72),
    ]
    let sparkleTop = theme == .tinted ? Palette.tintSparkle.cgColor : Palette.brassBright.cgColor
    let sparkleBottom = theme == .tinted ? RGBA(hex: 0xD0D0D0).cgColor : Palette.brassGold.cgColor

    for (pos, rad, alpha) in sparkles {
        ctx.saveGState()
        ctx.setAlpha(alpha)
        ctx.translateBy(x: pos.x, y: pos.y)
        let sp = createSparklePath(radius: rad)
        ctx.setShadow(
            offset: .zero,
            blur: 14,
            color: (theme == .tinted ? RGBA(hex: 0xFFFFFF, alpha: 0.4) : RGBA(hex: 0xE3B95B, alpha: 0.55)).cgColor
        )
        fillPathWithLinearGradient(
            ctx: ctx,
            path: sp,
            topColor: sparkleTop,
            bottomColor: sparkleBottom,
            start: CGPoint(x: 0, y: -rad),
            end: CGPoint(x: 0, y: rad)
        )
        ctx.restoreGState()
    }

    ctx.restoreGState()
}

// MARK: - Canvas Rendering Helpers

func makeBitmapContext(width: Int, height: Int, opaque: Bool = false) -> CGContext {
    let cs = CGColorSpace(name: CGColorSpace.sRGB)!
    let alphaInfo: CGImageAlphaInfo = opaque ? .noneSkipLast : .premultipliedLast
    guard let ctx = CGContext(
        data: nil,
        width: width,
        height: height,
        bitsPerComponent: 8,
        bytesPerRow: width * 4,
        space: cs,
        bitmapInfo: alphaInfo.rawValue
    ) else {
        fatalError("Failed to create CGContext (\(width)x\(height))")
    }
    ctx.interpolationQuality = .high
    ctx.setAllowsAntialiasing(true)
    ctx.setShouldAntialias(true)
    // Flip to top-left origin
    ctx.translateBy(x: 0, y: CGFloat(height))
    ctx.scaleBy(x: 1, y: -1)
    return ctx
}

func optimizePNGInPlace(_ url: URL) {
    let pngcrush = "/Applications/Xcode.app/Contents/Developer/usr/bin/pngcrush"
    guard fileManager.isExecutableFile(atPath: pngcrush) else { return }
    let tmpOut = url.deletingLastPathComponent().appendingPathComponent(".opt_" + url.lastPathComponent)
    let p = Process()
    p.executableURL = URL(fileURLWithPath: pngcrush)
    p.arguments = ["-q", "-reduce", "-rem", "alla", url.path, tmpOut.path]
    p.standardOutput = FileHandle.nullDevice
    p.standardError = FileHandle.nullDevice
    if (try? p.run()) != nil {
        p.waitUntilExit()
        if p.terminationStatus == 0, fileManager.fileExists(atPath: tmpOut.path) {
            try? fileManager.removeItem(at: url)
            try? fileManager.moveItem(at: tmpOut, to: url)
        } else {
            try? fileManager.removeItem(at: tmpOut)
        }
    }
}

func savePNG(_ image: CGImage, to url: URL, optimize: Bool = true) {
    try? fileManager.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
    guard let dest = CGImageDestinationCreateWithURL(url as CFURL, UTType.png.identifier as CFString, 1, nil) else {
        fatalError("Failed to create PNG destination: \(url.path)")
    }
    CGImageDestinationAddImage(dest, image, nil)
    guard CGImageDestinationFinalize(dest) else {
        fatalError("Failed to finalize PNG: \(url.path)")
    }
    if optimize {
        optimizePNGInPlace(url)
    }
}

func renderFullBleedIcon(size: Int, theme: IconTheme, contentScale: CGFloat = 1.0, drawBrassFrame: Bool = true) -> CGImage {
    // Opaque RGB24 (no alpha channel) for App Store Connect & Google Play compliance
    let ctx = makeBitmapContext(width: size, height: size, opaque: true)
    let fSize = CGFloat(size)
    drawFeltBackground(ctx: ctx, size: fSize, theme: theme, drawBrassFrame: drawBrassFrame)
    drawFannedAces(ctx: ctx, size: fSize, theme: theme, contentScale: contentScale)
    return ctx.makeImage()!
}

func renderAdaptiveForeground(size: Int) -> CGImage {
    let ctx = makeBitmapContext(width: size, height: size)
    // Android adaptive safe zone is 66/108 (61.1%), visible zone 72/108 (66.7%).
    // Scale 0.69 places cards comfortably inside the 66dp circle while staying bold.
    drawFannedAces(ctx: ctx, size: CGFloat(size), theme: .light, contentScale: 0.69)
    return ctx.makeImage()!
}

func renderMaskedIcon(size: Int, clipPath: (CGFloat) -> CGPath, plateInsetRatio: CGFloat = 0.0, dropShadow: Bool = false) -> CGImage {
    let ctx = makeBitmapContext(width: size, height: size)
    let fSize = CGFloat(size)
    let inset = fSize * plateInsetRatio
    let innerSize = fSize - inset * 2

    if dropShadow {
        ctx.saveGState()
        ctx.translateBy(x: inset, y: inset)
        ctx.setShadow(
            offset: CGSize(width: 0, height: -fSize * 0.018),
            blur: fSize * 0.032,
            color: RGBA(hex: 0x000000, alpha: 0.40).cgColor
        )
        ctx.addPath(clipPath(innerSize))
        ctx.setFillColor(RGBA(hex: 0x051F16, alpha: 1.0).cgColor)
        ctx.fillPath()
        ctx.restoreGState()
    }

    ctx.saveGState()
    ctx.translateBy(x: inset, y: inset)
    ctx.addPath(clipPath(innerSize))
    ctx.clip()
    drawFeltBackground(ctx: ctx, size: innerSize, theme: .light, drawBrassFrame: true)
    drawFannedAces(ctx: ctx, size: innerSize, theme: .light, contentScale: 1.06)

    // Subtle specular top-edge bevel for macOS/Desktop polish
    if dropShadow {
        let clip = clipPath(innerSize)
        ctx.addPath(clip)
        ctx.setStrokeColor(RGBA(hex: 0xE3B95B, alpha: 0.25).cgColor)
        ctx.setLineWidth(max(1.5, innerSize * 0.004))
        ctx.strokePath()
    }
    ctx.restoreGState()

    return ctx.makeImage()!
}

// MARK: - Shell Tool Runners

func runProcess(_ executable: String, _ arguments: [String]) {
    let p = Process()
    p.executableURL = URL(fileURLWithPath: executable)
    p.arguments = arguments
    let pipe = Pipe()
    p.standardError = pipe
    try! p.run()
    p.waitUntilExit()
    if p.terminationStatus != 0 {
        let err = String(data: pipe.fileHandleForReading.readDataToEndOfFile(), encoding: .utf8) ?? ""
        fatalError("Command failed (\(executable) \(arguments.joined(separator: " "))): \(err)")
    }
}

func saveWebP(_ image: CGImage, to url: URL, tempDir: URL) {
    let tmpPNG = tempDir.appendingPathComponent(UUID().uuidString + ".png")
    savePNG(image, to: tmpPNG, optimize: false)
    try? fileManager.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
    runProcess("/opt/homebrew/bin/cwebp", ["-quiet", "-lossless", tmpPNG.path, "-o", url.path])
    try? fileManager.removeItem(at: tmpPNG)
}

// MARK: - Generate All Targets

let tempDir = fileManager.temporaryDirectory.appendingPathComponent("mm_icons_\(UUID().uuidString)")
try! fileManager.createDirectory(at: tempDir, withIntermediateDirectories: true)
defer { try? fileManager.removeItem(at: tempDir) }

print("Generating Card Room Editorial icons...")

// 1. iOS AppIcon.appiconset (Light, Dark, Tinted 1024x1024)
let iosIconSet = repoRoot.appendingPathComponent("iosApp/iosApp/Assets.xcassets/AppIcon.appiconset")
let iosLight = renderFullBleedIcon(size: 1024, theme: .light, contentScale: 1.06, drawBrassFrame: true)
let iosDark = renderFullBleedIcon(size: 1024, theme: .dark, contentScale: 1.06, drawBrassFrame: true)
let iosTinted = renderFullBleedIcon(size: 1024, theme: .tinted, contentScale: 1.06, drawBrassFrame: false)

savePNG(iosLight, to: iosIconSet.appendingPathComponent("AppIcon-Light.png"))
savePNG(iosDark, to: iosIconSet.appendingPathComponent("AppIcon-Dark.png"))
savePNG(iosTinted, to: iosIconSet.appendingPathComponent("AppIcon-Tinted.png"))

// 2. Android Play Store (512x512 full bleed)
let playStoreImg = renderFullBleedIcon(size: 512, theme: .light, contentScale: 1.06, drawBrassFrame: true)
savePNG(playStoreImg, to: repoRoot.appendingPathComponent("androidApp/src/main/ic_launcher-playstore.png"))

// 3. Android Mipmaps (Adaptive Foreground + Legacy Square/Round)
let androidRes = repoRoot.appendingPathComponent("androidApp/src/main/res")
let densities: [(name: String, legacyPx: Int, adaptivePx: Int)] = [
    ("mdpi", 48, 108),
    ("hdpi", 72, 162),
    ("xhdpi", 96, 216),
    ("xxhdpi", 144, 324),
    ("xxxhdpi", 192, 432),
]

for d in densities {
    let dir = androidRes.appendingPathComponent("mipmap-\(d.name)")

    // Transparent adaptive foreground
    let fg = renderAdaptiveForeground(size: d.adaptivePx)
    saveWebP(fg, to: dir.appendingPathComponent("ic_launcher_foreground.webp"), tempDir: tempDir)

    // Legacy rounded-square icon
    let legacySquare = renderMaskedIcon(
        size: d.legacyPx,
        clipPath: { s in createRoundedRectPath(rect: CGRect(x: 0, y: 0, width: s, height: s), radius: s * 0.22) },
        plateInsetRatio: 0.04,
        dropShadow: true
    )
    saveWebP(legacySquare, to: dir.appendingPathComponent("ic_launcher.webp"), tempDir: tempDir)

    // Legacy round icon
    let legacyRound = renderMaskedIcon(
        size: d.legacyPx,
        clipPath: { s in CGPath(ellipseIn: CGRect(x: 0, y: 0, width: s, height: s), transform: nil) },
        plateInsetRatio: 0.04,
        dropShadow: true
    )
    saveWebP(legacyRound, to: dir.appendingPathComponent("ic_launcher_round.webp"), tempDir: tempDir)
}

// 4. Desktop Dev Window Runtime Icon (256x256 PNG)
func renderMacOSIcon(size: Int) -> CGImage {
    renderMaskedIcon(
        size: size,
        clipPath: { s in createRoundedRectPath(rect: CGRect(x: 0, y: 0, width: s, height: s), radius: s * 0.2237) },
        plateInsetRatio: 0.095,
        dropShadow: true
    )
}

let runtimeImg = renderMaskedIcon(
    size: 256,
    clipPath: { s in createRoundedRectPath(rect: CGRect(x: 0, y: 0, width: s, height: s), radius: s * 0.20) },
    plateInsetRatio: 0.04,
    dropShadow: true
)
savePNG(runtimeImg, to: repoRoot.appendingPathComponent("desktopApp/src/main/resources/app_icon.png"))

// 5. Optional Visual Verification Contact Sheet
if let previewDir = previewOutputDir {
    try? fileManager.createDirectory(at: previewDir, withIntermediateDirectories: true)
    let sheetW = 1400
    let sheetH = 920
    let ctx = makeBitmapContext(width: sheetW, height: sheetH)
    ctx.setFillColor(RGBA(hex: 0x16191D).cgColor)
    ctx.fill(CGRect(x: 0, y: 0, width: sheetW, height: sheetH))

    func drawImageInBox(_ img: CGImage, rect: CGRect, mask: ((CGRect) -> CGPath)? = nil) {
        ctx.saveGState()
        if let mask = mask {
            ctx.addPath(mask(rect))
            ctx.clip()
        }
        // CGContext.draw expects Y-up image orientation relative to flipped context
        ctx.translateBy(x: rect.minX, y: rect.maxY)
        ctx.scaleBy(x: 1, y: -1)
        ctx.draw(img, in: CGRect(x: 0, y: 0, width: rect.width, height: rect.height))
        ctx.restoreGState()
    }

    // Row 1: iOS Light, iOS Dark, iOS Tinted, macOS Dock
    let iosMask: (CGRect) -> CGPath = { r in createRoundedRectPath(rect: r, radius: r.width * 0.2237) }
    drawImageInBox(iosLight, rect: CGRect(x: 60, y: 60, width: 280, height: 280), mask: iosMask)
    drawImageInBox(iosDark, rect: CGRect(x: 390, y: 60, width: 280, height: 280), mask: iosMask)
    drawImageInBox(iosTinted, rect: CGRect(x: 720, y: 60, width: 280, height: 280), mask: iosMask)
    drawImageInBox(renderMacOSIcon(size: 512), rect: CGRect(x: 1050, y: 60, width: 280, height: 280))

    // Row 2: Android Adaptive Composite in Circle, Squircle, Rounded Square, Teardrop
    let adaptiveComposite = { () -> CGImage in
        let c = makeBitmapContext(width: 432, height: 432)
        drawFeltBackground(ctx: c, size: 432, theme: .light, drawBrassFrame: false)
        drawFannedAces(ctx: c, size: 432, theme: .light, contentScale: 0.69)
        return c.makeImage()!
    }()
    // Crop center 72/108 of 432 (= 288x288 starting at 72,72) to simulate Android launcher viewport
    let cropRect = CGRect(x: 72, y: 72, width: 288, height: 288)
    let croppedAdaptive = adaptiveComposite.cropping(to: cropRect)!

    drawImageInBox(croppedAdaptive, rect: CGRect(x: 60, y: 420, width: 240, height: 240), mask: { r in
        CGPath(ellipseIn: r, transform: nil)
    })
    drawImageInBox(croppedAdaptive, rect: CGRect(x: 340, y: 420, width: 240, height: 240), mask: { r in
        createRoundedRectPath(rect: r, radius: r.width * 0.28)
    })
    drawImageInBox(croppedAdaptive, rect: CGRect(x: 620, y: 420, width: 240, height: 240), mask: { r in
        createRoundedRectPath(rect: r, radius: r.width * 0.16)
    })
    // Transparent Adaptive Foreground preview on subtle checkerboard
    let fgRect = CGRect(x: 900, y: 420, width: 240, height: 240)
    ctx.setFillColor(RGBA(hex: 0x262A30).cgColor)
    ctx.fill(fgRect)
    drawImageInBox(renderAdaptiveForeground(size: 432), rect: fgRect)

    // Small size legibility check (128px, 64px, 48px)
    drawImageInBox(runtimeImg, rect: CGRect(x: 1180, y: 420, width: 128, height: 128))
    drawImageInBox(runtimeImg, rect: CGRect(x: 1180, y: 570, width: 64, height: 64))
    drawImageInBox(runtimeImg, rect: CGRect(x: 1260, y: 586, width: 48, height: 48))

    // Labels for clarity
    let labelFont = CTFontCreateWithName("HelveticaNeue-Medium" as CFString, 20, nil)
    func drawLabel(_ text: String, x: CGFloat, y: CGFloat) {
        ctx.saveGState()
        ctx.textMatrix = CGAffineTransform(scaleX: 1, y: -1)
        let attrs: [NSAttributedString.Key: Any] = [
            NSAttributedString.Key(rawValue: kCTFontAttributeName as String): labelFont,
            NSAttributedString.Key(rawValue: kCTForegroundColorAttributeName as String): RGBA(hex: 0xD0D6DC).cgColor,
        ]
        let line = CTLineCreateWithAttributedString(NSAttributedString(string: text, attributes: attrs))
        ctx.textPosition = CGPoint(x: x, y: y)
        CTLineDraw(line, ctx)
        ctx.restoreGState()
    }
    drawLabel("iOS Light", x: 155, y: 375)
    drawLabel("iOS Dark", x: 485, y: 375)
    drawLabel("iOS Tinted", x: 810, y: 375)
    drawLabel("macOS Dock", x: 1125, y: 375)
    drawLabel("Android Circle", x: 112, y: 695)
    drawLabel("Android Squircle", x: 382, y: 695)
    drawLabel("Android Rounded", x: 658, y: 695)
    drawLabel("Adaptive FG (108dp)", x: 922, y: 695)
    drawLabel("Small Sizes", x: 1190, y: 695)

    // Safe-zone guide circle on Adaptive FG preview
    ctx.saveGState()
    ctx.setStrokeColor(RGBA(hex: 0xE3B95B, alpha: 0.45).cgColor)
    ctx.setLineDash(phase: 0, lengths: [6, 4])
    ctx.setLineWidth(1.5)
    let safeDiam = fgRect.width * (66.0 / 108.0)
    let safeOffset = (fgRect.width - safeDiam) / 2.0
    ctx.strokeEllipse(in: CGRect(x: fgRect.minX + safeOffset, y: fgRect.minY + safeOffset, width: safeDiam, height: safeDiam))
    ctx.restoreGState()

    savePNG(ctx.makeImage()!, to: previewDir.appendingPathComponent("launcher_icons_preview.png"))
}

print("Done! All launcher icons generated successfully.")
