package no1.farabank.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MuseumRepositoryTest {
    @Test
    fun refreshReplacesStoredObjects() = runTest {
        val storage = InMemoryMuseumStorage()
        val first = museumObject(objectId = 1, title = "First")
        val second = museumObject(objectId = 2, title = "Second")
        storage.saveObjects(listOf(first))
        val repository = MuseumRepository(
            museumApi = object : MuseumApi {
                override suspend fun getData(): List<MuseumObject> = listOf(second)
            },
            museumStorage = storage,
        )

        repository.refresh()

        assertEquals(listOf(second), repository.getObjects().first())
        assertEquals(second, repository.getObjectById(2).first())
        assertNull(repository.getObjectById(1).first())
    }
}

private fun museumObject(objectId: Int, title: String) = MuseumObject(
    objectID = objectId,
    title = title,
    artistDisplayName = "Artist",
    medium = "Oil",
    dimensions = "10 x 10",
    objectURL = "https://example.test/$objectId",
    objectDate = "1900",
    primaryImage = "",
    primaryImageSmall = "",
    repository = "Test",
    department = "Paintings",
    creditLine = "Gift",
)
