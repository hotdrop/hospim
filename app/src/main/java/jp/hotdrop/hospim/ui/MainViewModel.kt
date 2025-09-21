package jp.hotdrop.hospim.ui

import dagger.hilt.android.lifecycle.HiltViewModel
import jp.hotdrop.hospim.usecase.DailyRecordUseCase
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val dailyRecordUseCase: DailyRecordUseCase
) : BaseViewModel() {

}