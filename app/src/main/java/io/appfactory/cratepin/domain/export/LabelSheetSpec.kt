package io.appfactory.cratepin.domain.export

import androidx.annotation.StringRes
import io.appfactory.cratepin.R

data class SheetGrid(val columns: Int, val rows: Int)

data class SheetPageFrame(val widthPt: Int, val heightPt: Int, val marginLeftPt: Float, val marginTopPt: Float)

data class LabelCellGeometry(
    val widthPt: Float,
    val heightPt: Float,
    val horizontalGapPt: Float,
    val verticalGapPt: Float,
)

enum class LabelSheetTemplate(
    val displayName: String,
    val subtitle: String,
    private val grid: SheetGrid,
    private val pageFrame: SheetPageFrame,
    private val cell: LabelCellGeometry,
) {
    AVERY_5160(
        displayName = "Avery 5160 (30-Up)",
        subtitle = "3 × 10 compact bin stickers (1\" × 2-5/8\")",
        grid = SheetGrid(columns = 3, rows = 10),
        pageFrame = SheetPageFrame(widthPt = 612, heightPt = 792, marginLeftPt = 14f, marginTopPt = 36f),
        cell = LabelCellGeometry(widthPt = 189f, heightPt = 72f, horizontalGapPt = 9f, verticalGapPt = 0f),
    ),
    AVERY_5163(
        displayName = "Avery 5163 (10-Up)",
        subtitle = "2 × 5 tote shipping labels (2\" × 4\")",
        grid = SheetGrid(columns = 2, rows = 5),
        pageFrame = SheetPageFrame(widthPt = 612, heightPt = 792, marginLeftPt = 12f, marginTopPt = 36f),
        cell = LabelCellGeometry(widthPt = 288f, heightPt = 144f, horizontalGapPt = 12f, verticalGapPt = 0f),
    ),
    AVERY_5164(
        displayName = "Avery 5164 (6-Up)",
        subtitle = "2 × 3 large crate & manifest labels (3-1/3\" × 4\")",
        grid = SheetGrid(columns = 2, rows = 3),
        pageFrame = SheetPageFrame(widthPt = 612, heightPt = 792, marginLeftPt = 12f, marginTopPt = 36f),
        cell = LabelCellGeometry(widthPt = 288f, heightPt = 240f, horizontalGapPt = 12f, verticalGapPt = 0f),
    ),
    THERMAL_4X6(
        displayName = "Thermal 4×6 Roll (1-Up)",
        subtitle = "Direct thermal shipping/moving tote label",
        grid = SheetGrid(columns = 1, rows = 1),
        pageFrame = SheetPageFrame(widthPt = 288, heightPt = 432, marginLeftPt = 12f, marginTopPt = 12f),
        cell = LabelCellGeometry(widthPt = 264f, heightPt = 408f, horizontalGapPt = 0f, verticalGapPt = 0f),
    ),
    ;

    val columns: Int get() = grid.columns
    val rows: Int get() = grid.rows
    val pageWidthPt: Int get() = pageFrame.widthPt
    val pageHeightPt: Int get() = pageFrame.heightPt
    val marginLeftPt: Float get() = pageFrame.marginLeftPt
    val marginTopPt: Float get() = pageFrame.marginTopPt
    val labelWidthPt: Float get() = cell.widthPt
    val labelHeightPt: Float get() = cell.heightPt
    val horizontalGapPt: Float get() = cell.horizontalGapPt
    val verticalGapPt: Float get() = cell.verticalGapPt
    val labelsPerPage: Int get() = columns * rows

    @get:StringRes
    val displayNameRes: Int
        get() = when (this) {
            AVERY_5160 -> R.string.template_avery_5160_name
            AVERY_5163 -> R.string.template_avery_5163_name
            AVERY_5164 -> R.string.template_avery_5164_name
            THERMAL_4X6 -> R.string.template_thermal_4x6_name
        }

    @get:StringRes
    val subtitleRes: Int
        get() = when (this) {
            AVERY_5160 -> R.string.template_avery_5160_subtitle
            AVERY_5163 -> R.string.template_avery_5163_subtitle
            AVERY_5164 -> R.string.template_avery_5164_subtitle
            THERMAL_4X6 -> R.string.template_thermal_4x6_subtitle
        }
}

data class LabelSlotPlacement(
    val pageIndex: Int,
    val row: Int,
    val column: Int,
    val leftPt: Float,
    val topPt: Float,
    val widthPt: Float,
    val heightPt: Float,
)

object LabelSheetPaginator {
    fun computePlacements(
        template: LabelSheetTemplate,
        labelCount: Int,
        startSlotOffset: Int = 0,
    ): List<LabelSlotPlacement> {
        if (labelCount <= 0) return emptyList()
        val perPage = template.labelsPerPage.coerceAtLeast(1)
        val safeOffset = startSlotOffset.coerceIn(0, perPage - 1)
        return (0 until labelCount).map { idx ->
            val absoluteSlot = safeOffset + idx
            val pageIndex = absoluteSlot / perPage
            val slotInPage = absoluteSlot % perPage
            val row = slotInPage / template.columns
            val col = slotInPage % template.columns
            val left = template.marginLeftPt + col * (template.labelWidthPt + template.horizontalGapPt)
            val top = template.marginTopPt + row * (template.labelHeightPt + template.verticalGapPt)
            LabelSlotPlacement(
                pageIndex = pageIndex,
                row = row,
                column = col,
                leftPt = left,
                topPt = top,
                widthPt = template.labelWidthPt,
                heightPt = template.labelHeightPt,
            )
        }
    }

    fun pageCount(template: LabelSheetTemplate, labelCount: Int, startSlotOffset: Int = 0): Int {
        if (labelCount <= 0) return 0
        val perPage = template.labelsPerPage.coerceAtLeast(1)
        val safeOffset = startSlotOffset.coerceIn(0, perPage - 1)
        return ((safeOffset + labelCount - 1) / perPage) + 1
    }
}
