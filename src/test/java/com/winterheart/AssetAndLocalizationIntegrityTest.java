package com.winterheart;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class AssetAndLocalizationIntegrityTest {
    private static final Path RES = Path.of("src/main/resources");
    private static final Path ASSETS = RES.resolve("assets/winterheart");
    private static final Path DATA = RES.resolve("data/winterheart");

    @Test
    void localizationFilesHaveIdenticalNonEmptyKeys() throws IOException {
        JsonObject en = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject ru = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/ru_ru.json"), StandardCharsets.UTF_8)).getAsJsonObject();

        Set<String> enKeys = en.keySet();
        Set<String> ruKeys = ru.keySet();
        assertEquals(enKeys, ruKeys, "en_us.json and ru_ru.json must have identical keys");
        assertTrue(enKeys.size() > 70, "Expected comprehensive localization entries");

        for (String key : enKeys) {
            assertFalse(en.get(key).getAsString().isBlank(), "Empty EN value for " + key);
            assertFalse(ru.get(key).getAsString().isBlank(), "Empty RU value for " + key);
        }
    }

    @Test
    void allSoundsExistAndAreValidOggVorbis() throws IOException {
        JsonObject sounds = JsonParser.parseString(Files.readString(ASSETS.resolve("sounds.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        assertTrue(sounds.size() >= 18);

        for (Map.Entry<String, JsonElement> entry : sounds.entrySet()) {
            JsonObject evt = entry.getValue().getAsJsonObject();
            JsonArray arr = evt.getAsJsonArray("sounds");
            assertFalse(arr.isEmpty(), "No sound files for " + entry.getKey());
            for (JsonElement elem : arr) {
                String name = elem.getAsJsonObject().get("name").getAsString();
                assertTrue(name.startsWith("winterheart:"));
                String rel = name.substring("winterheart:".length());
                Path ogg = ASSETS.resolve("sounds").resolve(rel + ".ogg");
                assertTrue(Files.exists(ogg), "Missing OGG file: " + ogg);
                byte[] magic = new byte[4];
                try (InputStream is = Files.newInputStream(ogg)) {
                    assertEquals(4, is.read(magic));
                }
                assertEquals("OggS", new String(magic, StandardCharsets.US_ASCII), "Invalid OGG header: " + ogg);
            }
        }
    }

    @Test
    void allModelsReferenceExistingTextures() throws IOException {
        List<Path> modelFiles;
        try (Stream<Path> s = Files.walk(ASSETS.resolve("models"))) {
            modelFiles = s.filter(p -> p.toString().endsWith(".json")).toList();
        }
        assertFalse(modelFiles.isEmpty());

        for (Path mf : modelFiles) {
            JsonObject obj = JsonParser.parseString(Files.readString(mf, StandardCharsets.UTF_8)).getAsJsonObject();
            if (obj.has("textures")) {
                JsonObject textures = obj.getAsJsonObject("textures");
                for (String key : textures.keySet()) {
                    String val = textures.get(key).getAsString();
                    if (val.startsWith("winterheart:")) {
                        String rel = val.substring("winterheart:".length());
                        Path tex = ASSETS.resolve("textures").resolve(rel + ".png");
                        assertTrue(Files.exists(tex), "Missing texture " + tex + " referenced by " + mf);
                    }
                }
            }
        }
    }

    @Test
    void allStructuresParseAsValidMc1211GzipNbt() throws IOException {
        List<Path> nbtFiles;
        try (Stream<Path> s = Files.walk(DATA.resolve("structure"))) {
            nbtFiles = s.filter(p -> p.toString().endsWith(".nbt")).toList();
        }
        assertEquals(7, nbtFiles.size(), "Expected 4 legend structures + 3 village templates");

        for (Path nbtPath : nbtFiles) {
            CompoundTag tag = NbtIo.readCompressed(nbtPath, NbtAccounter.unlimitedHeap());
            assertEquals(3955, tag.getInt("DataVersion"), "Wrong DataVersion in " + nbtPath);
            assertTrue(tag.contains("palette"), "Missing palette in " + nbtPath);
            assertTrue(tag.contains("blocks"), "Missing blocks in " + nbtPath);
            assertTrue(tag.contains("size"), "Missing size in " + nbtPath);
        }
    }
}
