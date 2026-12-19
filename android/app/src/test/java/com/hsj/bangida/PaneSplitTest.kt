package com.hsj.bangida

import com.hsj.bangida.ui.adaptive.PaneSplit
import org.junit.Assert.assertEquals
import org.junit.Test

class PaneSplitTest {
    @Test fun noHingeUsesDefaultFraction() {
        assertEquals(PaneSplit.Result(450, 0), PaneSplit.compute(0, 1000, null, null, 0.45f))
    }

    @Test fun splitsAtHingeRelativeToContainer() {
        // 컨테이너가 레일(160px) 오른쪽에서 시작하고 힌지는 창의 700~720px
        assertEquals(PaneSplit.Result(540, 20), PaneSplit.compute(160, 1240, 700, 720, 0.5f))
    }

    @Test fun ignoresHingeThatLeavesAPaneTooNarrow() {
        assertEquals(PaneSplit.Result(500, 0), PaneSplit.compute(0, 1000, 100, 100, 0.5f))
        assertEquals(PaneSplit.Result(500, 0), PaneSplit.compute(0, 1000, 1500, 1500, 0.5f))
    }

    @Test fun gridPaddingCentersColumnBoundaryOnHinge() {
        // 컨테이너 160~1400px, 힌지 중심 700px → 왼쪽 열 경계가 700px에 오도록 오른쪽에 여백
        val (start, end) = PaneSplit.gridPadding(160, 1240, 700, 700)
        assertEquals(0, start)
        assertEquals(160, end)
        val contentWidth = 1240 - start - end
        assertEquals(700, 160 + start + contentWidth / 2)
    }

    @Test fun gridPaddingIgnoresHingeOutside() {
        assertEquals(0 to 0, PaneSplit.gridPadding(0, 500, 800, 800))
    }
}
