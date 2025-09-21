package jp.hotdrop.hospim.ui.medicine

import dagger.hilt.android.lifecycle.HiltViewModel
import jp.hotdrop.hospim.ui.BaseViewModel
import jp.hotdrop.hospim.usecase.MedicineUseCase
import javax.inject.Inject

@HiltViewModel
class MedicineViewModel @Inject constructor(
    private val medicineUseCase: MedicineUseCase
) : BaseViewModel() {
}