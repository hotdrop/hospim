package jp.hotdrop.hospim.ui.dailyrecord

import dagger.hilt.android.lifecycle.HiltViewModel
import jp.hotdrop.hospim.usecase.DailyRecordUseCase
import javax.inject.Inject

@HiltViewModel
class DailyRecordViewModel @Inject constructor(
    private val useCase: DailyRecordUseCase
) {
    // TODO
}