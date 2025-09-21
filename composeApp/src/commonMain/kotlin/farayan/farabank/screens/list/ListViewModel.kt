package farayan.farabank.screens.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import farayan.farabank.data.BankAccountRepo
import farayan.farabank.data.MuseumObject
import farayan.farabank.data.MuseumRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class ListViewModel(museumRepository: MuseumRepository, bankAccountRepo: BankAccountRepo) : ViewModel() {
    val bankAccountsSize = bankAccountRepo.count()
    val objects: StateFlow<List<MuseumObject>> =
        museumRepository.getObjects()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
