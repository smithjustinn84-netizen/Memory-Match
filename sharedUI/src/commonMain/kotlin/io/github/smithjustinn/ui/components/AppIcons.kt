package io.github.smithjustinn.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private const val ICON_VIEWPORT = 24.0f
private const val DEFAULT_STROKE_WIDTH = 1.85f
private const val CHEVRON_STROKE_WIDTH = 2.0f
private const val FINE_STROKE_WIDTH = 1.45f
private const val CHIP_OUTER_STROKE_WIDTH = 1.75f
private const val CHIP_SPOT_STROKE_WIDTH = 1.95f

private val IconInk = SolidColor(Color.Black)

private fun buildIcon(
    name: String,
    block: ImageVector.Builder.() -> Unit,
): ImageVector =
    ImageVector
        .Builder(
            name = name,
            defaultWidth = ICON_VIEWPORT.dp,
            defaultHeight = ICON_VIEWPORT.dp,
            viewportWidth = ICON_VIEWPORT,
            viewportHeight = ICON_VIEWPORT,
        ).apply(block)
        .build()

private fun ImageVector.Builder.strokePath(
    strokeWidth: Float = DEFAULT_STROKE_WIDTH,
    cap: StrokeCap = StrokeCap.Round,
    join: StrokeJoin = StrokeJoin.Round,
    pathBuilder: PathBuilder.() -> Unit,
) {
    path(
        fill = null,
        stroke = IconInk,
        strokeLineWidth = strokeWidth,
        strokeLineCap = cap,
        strokeLineJoin = join,
        pathBuilder = pathBuilder,
    )
}

private fun ImageVector.Builder.fillPath(
    fillType: PathFillType = PathFillType.NonZero,
    pathBuilder: PathBuilder.() -> Unit,
) {
    path(
        fill = IconInk,
        pathFillType = fillType,
        pathBuilder = pathBuilder,
    )
}

private fun PathBuilder.circle(
    cx: Float,
    cy: Float,
    r: Float,
) {
    moveTo(cx + r, cy)
    arcTo(
        horizontalEllipseRadius = r,
        verticalEllipseRadius = r,
        theta = 0f,
        isMoreThanHalf = true,
        isPositiveArc = true,
        x1 = cx - r,
        y1 = cy,
    )
    arcTo(
        horizontalEllipseRadius = r,
        verticalEllipseRadius = r,
        theta = 0f,
        isMoreThanHalf = true,
        isPositiveArc = true,
        x1 = cx + r,
        y1 = cy,
    )
    close()
}

@Suppress("ktlint:standard:backing-property-naming", "MagicNumber", "LongMethod", "LargeClass")
object AppIcons {
    private var _chevronLeft: ImageVector? = null
    val ChevronLeft: ImageVector
        get() =
            _chevronLeft ?: buildIcon("ChevronLeft") {
                strokePath(strokeWidth = CHEVRON_STROKE_WIDTH) {
                    moveTo(14.5f, 6.0f)
                    lineTo(8.5f, 12.0f)
                    lineTo(14.5f, 18.0f)
                }
            }.also { _chevronLeft = it }

    private var _restart: ImageVector? = null
    val Restart: ImageVector
        get() =
            _restart ?: buildIcon("Restart") {
                strokePath {
                    // 295-degree clockwise refresh arc around (12, 12) with r = 7.5
                    moveTo(18.14f, 16.30f)
                    arcTo(
                        horizontalEllipseRadius = 7.5f,
                        verticalEllipseRadius = 7.5f,
                        theta = 0.0f,
                        isMoreThanHalf = true,
                        isPositiveArc = true,
                        x1 = 18.50f,
                        y1 = 8.25f,
                    )
                }
                strokePath {
                    moveTo(19.0f, 3.8f)
                    verticalLineTo(8.5f)
                    horizontalLineTo(14.3f)
                }
            }.also { _restart = it }

    private var _settings: ImageVector? = null
    val Settings: ImageVector
        get() =
            _settings ?: buildIcon("Settings") {
                // Sleek 8-tooth precision gear outline
                strokePath(strokeWidth = 1.75f) {
                    moveTo(12.22f, 2.0f)
                    horizontalLineToRelative(-0.44f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, -2.0f, 2.0f)
                    verticalLineToRelative(0.18f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, true, -1.0f, 1.73f)
                    lineToRelative(-0.43f, 0.25f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, true, -2.0f, 0.0f)
                    lineToRelative(-0.15f, -0.08f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, -2.73f, 0.73f)
                    lineToRelative(-0.22f, 0.38f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, 0.73f, 2.73f)
                    lineToRelative(0.15f, 0.1f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, true, 1.0f, 1.72f)
                    verticalLineToRelative(0.51f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, true, -1.0f, 1.74f)
                    lineToRelative(-0.15f, 0.09f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, -0.73f, 2.73f)
                    lineToRelative(0.22f, 0.38f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, 2.73f, 0.73f)
                    lineToRelative(0.15f, -0.08f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, true, 2.0f, 0.0f)
                    lineToRelative(0.43f, 0.25f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, true, 1.0f, 1.73f)
                    verticalLineTo(20.0f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, 2.0f, 2.0f)
                    horizontalLineToRelative(0.44f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, 2.0f, -2.0f)
                    verticalLineToRelative(-0.18f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, true, 1.0f, -1.73f)
                    lineToRelative(0.43f, -0.25f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, true, 2.0f, 0.0f)
                    lineToRelative(0.15f, 0.08f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, 2.73f, -0.73f)
                    lineToRelative(0.22f, -0.39f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, -0.73f, -2.73f)
                    lineToRelative(-0.15f, -0.08f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, true, -1.0f, -1.74f)
                    verticalLineToRelative(-0.5f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, true, 1.0f, -1.74f)
                    lineToRelative(0.15f, -0.09f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, 0.73f, -2.73f)
                    lineToRelative(-0.22f, -0.38f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, -2.73f, -0.73f)
                    lineToRelative(-0.15f, 0.08f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, true, -2.0f, 0.0f)
                    lineToRelative(-0.43f, -0.25f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, true, -1.0f, -1.73f)
                    verticalLineTo(4.0f)
                    arcToRelative(2.0f, 2.0f, 0.0f, false, false, -2.0f, -2.0f)
                    close()
                }
                strokePath(strokeWidth = 1.75f) {
                    circle(cx = 12.0f, cy = 12.0f, r = 3.0f)
                }
            }.also { _settings = it }

    private var _trophy: ImageVector? = null
    val Trophy: ImageVector
        get() =
            _trophy ?: buildIcon("Trophy") {
                // Main chalice cup
                strokePath(strokeWidth = 1.8f) {
                    moveTo(6.5f, 4.0f)
                    horizontalLineTo(17.5f)
                    verticalLineTo(9.8f)
                    curveTo(17.5f, 13.1f, 15.05f, 15.6f, 12.0f, 15.6f)
                    curveTo(8.95f, 15.6f, 6.5f, 13.1f, 6.5f, 9.8f)
                    close()
                }
                // Left handle joined seamlessly to the cup wall
                strokePath(strokeWidth = 1.8f) {
                    moveTo(6.5f, 5.6f)
                    horizontalLineTo(4.3f)
                    curveTo(3.2f, 5.6f, 2.5f, 6.45f, 2.5f, 7.6f)
                    curveTo(2.5f, 9.75f, 4.1f, 11.2f, 6.5f, 11.2f)
                }
                // Right handle joined seamlessly to the cup wall
                strokePath(strokeWidth = 1.8f) {
                    moveTo(17.5f, 5.6f)
                    horizontalLineTo(19.7f)
                    curveTo(20.8f, 5.6f, 21.5f, 6.45f, 21.5f, 7.6f)
                    curveTo(21.5f, 9.75f, 19.9f, 11.2f, 17.5f, 11.2f)
                }
                // Stem & stepped pedestal base
                strokePath(strokeWidth = 1.8f) {
                    moveTo(12.0f, 15.6f)
                    verticalLineTo(19.8f)
                    moveTo(7.5f, 20.0f)
                    horizontalLineTo(16.5f)
                    moveTo(9.4f, 19.8f)
                    curveTo(9.6f, 18.4f, 10.6f, 17.8f, 12.0f, 17.8f)
                    curveTo(13.4f, 17.8f, 14.4f, 18.4f, 14.6f, 19.8f)
                }
            }.also { _trophy = it }

    private var _volumeUp: ImageVector? = null
    val VolumeUp: ImageVector
        get() =
            _volumeUp ?: buildIcon("VolumeUp") {
                speakerBody()
                strokePath {
                    moveTo(15.2f, 9.0f)
                    curveTo(16.7f, 10.6f, 16.7f, 13.4f, 15.2f, 15.0f)
                    moveTo(18.2f, 6.2f)
                    curveTo(21.2f, 9.4f, 21.2f, 14.6f, 18.2f, 17.8f)
                }
            }.also { _volumeUp = it }

    private var _volumeDown: ImageVector? = null
    val VolumeDown: ImageVector
        get() =
            _volumeDown ?: buildIcon("VolumeDown") {
                speakerBody()
                strokePath {
                    moveTo(15.2f, 9.0f)
                    curveTo(16.7f, 10.6f, 16.7f, 13.4f, 15.2f, 15.0f)
                }
            }.also { _volumeDown = it }

    private var _volumeOff: ImageVector? = null
    val VolumeOff: ImageVector
        get() =
            _volumeOff ?: buildIcon("VolumeOff") {
                speakerBody()
                strokePath {
                    moveTo(15.6f, 9.4f)
                    lineTo(20.6f, 14.4f)
                    moveTo(20.6f, 9.4f)
                    lineTo(15.6f, 14.4f)
                }
            }.also { _volumeOff = it }

    private var _dateRange: ImageVector? = null
    val DateRange: ImageVector
        get() =
            _dateRange ?: buildIcon("DateRange") {
                strokePath {
                    // Rounded calendar frame
                    moveTo(5.8f, 4.5f)
                    horizontalLineTo(18.2f)
                    curveTo(19.47f, 4.5f, 20.5f, 5.53f, 20.5f, 6.8f)
                    verticalLineTo(18.2f)
                    curveTo(20.5f, 19.47f, 19.47f, 20.5f, 18.2f, 20.5f)
                    horizontalLineTo(5.8f)
                    curveTo(4.53f, 20.5f, 3.5f, 19.47f, 3.5f, 18.2f)
                    verticalLineTo(6.8f)
                    curveTo(3.5f, 5.53f, 4.53f, 4.5f, 5.8f, 4.5f)
                    close()
                    // Binding rings & header rule
                    moveTo(8.0f, 2.5f)
                    verticalLineTo(6.0f)
                    moveTo(16.0f, 2.5f)
                    verticalLineTo(6.0f)
                    moveTo(3.5f, 9.5f)
                    horizontalLineTo(20.5f)
                }
                fillPath {
                    circle(cx = 8.2f, cy = 14.2f, r = 1.15f)
                    circle(cx = 12.0f, cy = 14.2f, r = 1.15f)
                    circle(cx = 15.8f, cy = 14.2f, r = 1.15f)
                }
            }.also { _dateRange = it }

    private var _share: ImageVector? = null
    val Share: ImageVector
        get() =
            _share ?: buildIcon("Share") {
                strokePath {
                    circle(cx = 17.5f, cy = 5.5f, r = 2.6f)
                    circle(cx = 6.0f, cy = 12.0f, r = 2.6f)
                    circle(cx = 17.5f, cy = 18.5f, r = 2.6f)
                    moveTo(8.3f, 10.7f)
                    lineTo(15.2f, 6.8f)
                    moveTo(8.3f, 13.3f)
                    lineTo(15.2f, 17.2f)
                }
            }.also { _share = it }

    private var _visibilityOff: ImageVector? = null
    val VisibilityOff: ImageVector
        get() =
            _visibilityOff ?: buildIcon("VisibilityOff") {
                strokePath {
                    // Upper-right unbroken eyelid arc
                    moveTo(10.2f, 5.4f)
                    curveTo(10.8f, 5.25f, 11.4f, 5.2f, 12.0f, 5.2f)
                    curveTo(15.9f, 5.2f, 19.4f, 7.2f, 21.8f, 12.0f)
                    curveTo(21.05f, 13.5f, 20.1f, 14.75f, 19.0f, 15.75f)
                    // Lower-left unbroken eyelid arc
                    moveTo(15.8f, 17.95f)
                    curveTo(14.6f, 18.52f, 13.35f, 18.8f, 12.0f, 18.8f)
                    curveTo(8.1f, 18.8f, 4.6f, 16.8f, 2.2f, 12.0f)
                    curveTo(3.25f, 9.9f, 4.65f, 8.25f, 6.3f, 7.1f)
                    // Partial lower-left iris arc
                    moveTo(9.85f, 9.9f)
                    arcTo(3.0f, 3.0f, 0.0f, false, false, 14.1f, 14.15f)
                    // Clean diagonal strike-through
                    moveTo(3.0f, 3.0f)
                    lineTo(21.0f, 21.0f)
                }
            }.also { _visibilityOff = it }

    private var _visibility: ImageVector? = null
    val Visibility: ImageVector
        get() =
            _visibility ?: buildIcon("Visibility") {
                strokePath {
                    moveTo(2.2f, 12.0f)
                    curveTo(4.6f, 7.2f, 8.1f, 5.2f, 12.0f, 5.2f)
                    curveTo(15.9f, 5.2f, 19.4f, 7.2f, 21.8f, 12.0f)
                    curveTo(19.4f, 16.8f, 15.9f, 18.8f, 12.0f, 18.8f)
                    curveTo(8.1f, 18.8f, 4.6f, 16.8f, 2.2f, 12.0f)
                    close()
                    circle(cx = 12.0f, cy = 12.0f, r = 3.1f)
                }
                fillPath {
                    circle(cx = 12.0f, cy = 12.0f, r = 0.95f)
                }
            }.also { _visibility = it }

    private var _swapHoriz: ImageVector? = null
    val SwapHoriz: ImageVector
        get() =
            _swapHoriz ?: buildIcon("SwapHoriz") {
                strokePath {
                    // Upper right-pointing arrow
                    moveTo(4.0f, 8.0f)
                    horizontalLineTo(19.5f)
                    moveTo(15.7f, 4.2f)
                    lineTo(19.5f, 8.0f)
                    lineTo(15.7f, 11.8f)
                    // Lower left-pointing arrow
                    moveTo(20.0f, 16.0f)
                    horizontalLineTo(4.5f)
                    moveTo(8.3f, 12.2f)
                    lineTo(4.5f, 16.0f)
                    lineTo(8.3f, 19.8f)
                }
            }.also { _swapHoriz = it }

    private var _shield: ImageVector? = null
    val Shield: ImageVector
        get() =
            _shield ?: buildIcon("Shield") {
                // Classic heraldic pointed shield
                strokePath {
                    moveTo(12.0f, 2.5f)
                    lineTo(19.6f, 5.5f)
                    verticalLineTo(11.2f)
                    curveTo(19.6f, 16.1f, 16.3f, 19.85f, 12.0f, 21.5f)
                    curveTo(7.7f, 19.85f, 4.4f, 16.1f, 4.4f, 11.2f)
                    verticalLineTo(5.5f)
                    close()
                }
                // Inner Card Room diamond crest
                strokePath(strokeWidth = FINE_STROKE_WIDTH) {
                    moveTo(12.0f, 8.2f)
                    lineTo(14.6f, 11.5f)
                    lineTo(12.0f, 14.8f)
                    lineTo(9.4f, 11.5f)
                    close()
                }
            }.also { _shield = it }

    private fun ImageVector.Builder.speakerBody() {
        strokePath {
            moveTo(11.0f, 5.0f)
            lineTo(6.2f, 9.0f)
            horizontalLineTo(3.5f)
            curveTo(2.95f, 9.0f, 2.5f, 9.45f, 2.5f, 10.0f)
            verticalLineTo(14.0f)
            curveTo(2.5f, 14.55f, 2.95f, 15.0f, 3.5f, 15.0f)
            horizontalLineTo(6.2f)
            lineTo(11.0f, 19.0f)
            close()
        }
    }
}

@Suppress("ktlint:standard:backing-property-naming", "MagicNumber", "LongMethod")
object ShopIcons {
    private var _casinoChip: ImageVector? = null
    val CasinoChip: ImageVector
        get() =
            _casinoChip ?: buildIcon("CasinoChip") {
                // Outer chip rim
                strokePath(strokeWidth = CHIP_OUTER_STROKE_WIDTH) {
                    circle(cx = 12.0f, cy = 12.0f, r = 9.5f)
                }
                // Inner clay inlay ring
                strokePath(strokeWidth = FINE_STROKE_WIDTH) {
                    circle(cx = 12.0f, cy = 12.0f, r = 5.4f)
                }
                // 8 radial clay poker-chip edge spots (45-degree intervals, echoing PokerChip.kt)
                strokePath(
                    strokeWidth = CHIP_SPOT_STROKE_WIDTH,
                    cap = StrokeCap.Butt,
                ) {
                    // Cardinal spots (N, S, W, E)
                    moveTo(12.0f, 2.7f)
                    verticalLineTo(6.4f)
                    moveTo(12.0f, 17.6f)
                    verticalLineTo(21.3f)
                    moveTo(2.7f, 12.0f)
                    horizontalLineTo(6.4f)
                    moveTo(17.6f, 12.0f)
                    horizontalLineTo(21.3f)
                    // Intercardinal spots (NW, NE, SW, SE)
                    moveTo(5.42f, 5.42f)
                    lineTo(8.04f, 8.04f)
                    moveTo(18.58f, 5.42f)
                    lineTo(15.96f, 8.04f)
                    moveTo(5.42f, 18.58f)
                    lineTo(8.04f, 15.96f)
                    moveTo(18.58f, 18.58f)
                    lineTo(15.96f, 15.96f)
                }
                // Center Card Room diamond pip
                fillPath {
                    moveTo(12.0f, 9.4f)
                    lineTo(14.1f, 12.0f)
                    lineTo(12.0f, 14.6f)
                    lineTo(9.9f, 12.0f)
                    close()
                }
            }.also { _casinoChip = it }

    private var _shoppingCart: ImageVector? = null
    val ShoppingCart: ImageVector
        get() =
            _shoppingCart ?: buildIcon("ShoppingCart") {
                strokePath {
                    moveTo(2.5f, 4.2f)
                    horizontalLineTo(5.1f)
                    lineTo(7.4f, 14.5f)
                    curveTo(7.6f, 15.38f, 8.38f, 16.0f, 9.28f, 16.0f)
                    horizontalLineTo(17.5f)
                    curveTo(18.35f, 16.0f, 19.08f, 15.42f, 19.3f, 14.6f)
                    lineTo(20.9f, 8.0f)
                    horizontalLineTo(6.0f)
                }
                strokePath {
                    circle(cx = 9.2f, cy = 19.6f, r = 1.4f)
                    circle(cx = 17.2f, cy = 19.6f, r = 1.4f)
                }
            }.also { _shoppingCart = it }

    private var _checkCircle: ImageVector? = null
    val CheckCircle: ImageVector
        get() =
            _checkCircle ?: buildIcon("CheckCircle") {
                // Solid disc with bold cutout checkmark (high-contrast for MatchedBadge)
                fillPath(fillType = PathFillType.EvenOdd) {
                    circle(cx = 12.0f, cy = 12.0f, r = 10.0f)
                    moveTo(10.1f, 16.4f)
                    lineTo(6.1f, 12.4f)
                    curveTo(5.65f, 11.95f, 5.65f, 11.22f, 6.1f, 10.77f)
                    curveTo(6.55f, 10.32f, 7.28f, 10.32f, 7.73f, 10.77f)
                    lineTo(10.1f, 13.14f)
                    lineTo(16.27f, 6.97f)
                    curveTo(16.72f, 6.52f, 17.45f, 6.52f, 17.9f, 6.97f)
                    curveTo(18.35f, 7.42f, 18.35f, 8.15f, 17.9f, 8.6f)
                    close()
                }
            }.also { _checkCircle = it }
}
