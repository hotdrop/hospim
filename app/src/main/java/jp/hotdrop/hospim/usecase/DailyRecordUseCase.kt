package jp.hotdrop.hospim.usecase

import dagger.Reusable
import jp.hotdrop.hospim.model.AppCompletable
import jp.hotdrop.hospim.model.AppResult
import jp.hotdrop.hospim.model.DailyRecord
import jp.hotdrop.hospim.repository.DailyRecordRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@Reusable
class DailyRecordUseCase @Inject constructor(
    private val repository: DailyRecordRepository
) {
    fun observe(date: LocalDate): Flow<AppResult<DailyRecord?>> {
        return repository.observe(date)
    }

    fun observeAll(): Flow<AppResult<List<DailyRecord>>> {
        return repository.observeAll()
    }

    fun observeRange(start: LocalDate, endInclusive: LocalDate): Flow<AppResult<List<DailyRecord>>> {
        return repository.observeRange(start, endInclusive)
    }

    fun observeByMonth(yearMonth: YearMonth): Flow<AppResult<List<DailyRecord>>> {
        val start = yearMonth.atDay(1)
        val end = yearMonth.atEndOfMonth()
        return repository.observeRange(start, end)
    }

    suspend fun save(record: DailyRecord): AppCompletable {
        return repository.save(record)
    }
}