package farayan.farabank.screens.detail

import androidx.lifecycle.ViewModel
import farayan.farabank.data.MuseumObject
import farayan.farabank.data.MuseumRepository
import kotlinx.coroutines.flow.Flow

class DetailViewModel(private val museumRepository: MuseumRepository) : ViewModel() {
    fun getObject(objectId: Int): Flow<MuseumObject?> =
        museumRepository.getObjectById(objectId)
}
