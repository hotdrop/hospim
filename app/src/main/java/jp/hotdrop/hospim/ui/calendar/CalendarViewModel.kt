package jp.hotdrop.hospim.ui.calendar

import dagger.hilt.android.lifecycle.HiltViewModel
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.DailyRecordUseCase
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val useCase: DailyRecordUseCase
) : BaseViewModel() {
    // uiStateを必ず作る。直接データを保持しないこと
}