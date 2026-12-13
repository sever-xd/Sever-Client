package dev.sever.client.ui

import dev.sever.core.Conversation
import org.junit.Assert.*
import org.junit.Test

class InboxTest {
    private val chat = Conversation(87L,"Team","Группа","", "team",0L,5,false,false,listOf(7),0L)

    @Test fun archivedChatsRemainInExplicitTelegramFolders() {
        val archived = chat.copy(archived=true)
        assertFalse(Tab(0,"Все").contains(archived))
        assertTrue(Tab(-5,"Архив").contains(archived))
        assertTrue(Tab(7,"Проекты").contains(archived))
        assertFalse(Tab(8,"Друзья").contains(archived))
    }

    @Test fun categoriesAreSeparate() {
        val bot = chat.copy(kind="Бот")
        assertTrue(Tab(-3,"Боты").contains(bot))
        assertFalse(Tab(-1,"Личные").contains(bot))
        assertTrue(Tab(-4,"Группы").contains(chat))
    }
}
