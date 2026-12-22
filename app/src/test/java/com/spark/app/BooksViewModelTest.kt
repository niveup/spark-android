package com.spark.app

import com.spark.app.data.remote.BookDto
import com.spark.app.data.remote.DataResponse
import com.spark.app.data.remote.FeedItemDto
import com.spark.app.data.remote.FeedPage
import com.spark.app.data.remote.HealthData
import com.spark.app.data.remote.LoginData
import com.spark.app.data.remote.LoginRequest
import com.spark.app.data.remote.Revoked
import com.spark.app.data.remote.SessionCloseData
import com.spark.app.data.remote.SessionCloseRequest
import com.spark.app.data.remote.SessionOpenData
import com.spark.app.data.remote.SessionRequest
import com.spark.app.data.remote.SparkApi
import com.spark.app.data.remote.StateUpdateBody
import com.spark.app.data.remote.StatsData
import com.spark.app.data.remote.SubtitleCueDto
import com.spark.app.data.remote.BatchStateData
import com.spark.app.home.BooksUiState
import com.spark.app.home.BooksViewModel
import com.spark.app.home.categorizeBooks
import com.spark.app.sync.TokenReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class BooksViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `categorizeBooks precomputes all shelf lists`() {
        val books = listOf(
            BookDto(id = "1", title = "The 48 Laws of Power", author = "Robert Greene", hasAudio = true, isEditorsChoice = true),
            BookDto(id = "2", title = "The Art of War", author = "Sun Tzu", hasAudio = false),
            BookDto(id = "3", title = "Atomic Habits", author = "James Clear", hasAudio = true),
            BookDto(id = "4", title = "Pride and Prejudice", author = "Jane Austen", category = "Stories", hasAudio = false)
        )

        val content = categorizeBooks(books)

        assertEquals(books, content.books)
        assertEquals(listOf("1"), content.editorsChoice.map { it.id })
        assertEquals(listOf("2"), content.philosophy.map { it.id })
        assertEquals(listOf("1", "2", "3"), content.growth.map { it.id })
        assertEquals(listOf("4"), content.stories.map { it.id })
        assertEquals(listOf("1", "3"), content.audio.map { it.id })
        assertTrue(content.editorsChoice.isNotEmpty())
    }

    @Test
    fun `load surfaces refresh error without wiping loaded books and supports dismiss`() = runTest {
        var shouldFail = false
        val api = object : FakeSparkApi() {
            override suspend fun books(auth: String): DataResponse<List<BookDto>> {
                if (shouldFail) throw IOException("offline")
                return DataResponse(
                    listOf(BookDto(id = "1", title = "Atomic Habits", author = "James Clear", hasAudio = true))
                )
            }
        }
        val vm = BooksViewModel(api, TokenReader { "tok" }, ioDispatcher = testDispatcher, computeDispatcher = testDispatcher)

        vm.load()
        advanceUntilIdle()
        val initial = vm.state.value as? BooksUiState.Content
        assertNotNull(initial)
        assertEquals(1, initial?.books?.size)
        assertNull(initial?.refreshError)

        shouldFail = true
        vm.load(force = true)
        advanceUntilIdle()
        val afterFail = vm.state.value as? BooksUiState.Content
        assertNotNull(afterFail)
        assertEquals(1, afterFail?.books?.size)
        assertNotNull(afterFail?.refreshError)

        vm.dismissRefreshError()
        val dismissed = vm.state.value as? BooksUiState.Content
        assertNull(dismissed?.refreshError)
    }

    @Test
    fun `load maps 401 error to session expired copy`() = runTest {
        val errorBody = """{"error":{"code":"UNAUTHORIZED"}}""".toResponseBody("application/json".toMediaType())
        val api = object : FakeSparkApi() {
            override suspend fun books(auth: String): DataResponse<List<BookDto>> {
                throw HttpException(Response.error<Any>(401, errorBody))
            }
        }
        val vm = BooksViewModel(api, TokenReader { "tok" }, ioDispatcher = testDispatcher, computeDispatcher = testDispatcher)

        vm.load()
        advanceUntilIdle()
        val err = vm.state.value as? BooksUiState.Error
        assertNotNull(err)
        assertTrue(err!!.message.contains("Session expired"))
    }
}

private open class FakeSparkApi : SparkApi {
    override suspend fun health() = DataResponse(HealthData(ok = true))
    override suspend fun login(body: LoginRequest) = DataResponse(LoginData("", ""))
    override suspend fun logout(auth: String) = DataResponse(Revoked())
    override suspend fun feed(auth: String, limit: Int, cursor: String?, sessionId: String?, excludeSeen: Boolean) = FeedPage()
    override suspend fun postStateBatch(auth: String, body: StateUpdateBody) = DataResponse(BatchStateData())
    override suspend fun openSession(auth: String, body: SessionRequest) = DataResponse(SessionOpenData(""))
    override suspend fun closeSession(auth: String, id: String, body: SessionCloseRequest) = DataResponse(SessionCloseData(id))
    override suspend fun savedItems(auth: String, limit: Int, cursor: String?, q: String?) = FeedPage()
    override suspend fun item(auth: String, id: String): DataResponse<FeedItemDto> = error("unused")
    override suspend fun stats(auth: String) = DataResponse(StatsData())
    override suspend fun books(auth: String) = DataResponse<List<BookDto>>(emptyList())
    override suspend fun subtitles(key: String) = DataResponse<List<SubtitleCueDto>>(emptyList())
}
