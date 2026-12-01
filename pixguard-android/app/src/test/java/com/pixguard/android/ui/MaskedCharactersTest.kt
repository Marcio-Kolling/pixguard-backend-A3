package com.pixguard.android.ui
import org.junit.Assert.*
import org.junit.Test
class MaskedCharactersTest {
 @Test fun hidesEveryCharacterIncludingLastTyped(){val source=StringBuilder("Senha123!");val masked=MaskedCharacters(source);assertEquals("•••••••••",masked.toString());assertTrue((0 until masked.length).all{masked[it]=='•'});source.append("Z");assertEquals('•',masked[masked.length-1]);assertEquals(source.length,masked.length);assertEquals("•••",masked.subSequence(1,4))}
 @Test fun handlesClearedInput(){val source=StringBuilder("secret");val masked=MaskedCharacters(source);source.clear();assertEquals(0,masked.length);assertEquals("",masked.toString())}
}
