import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.the

plugins {
    id("dev.architectury.loom") version "1.7.435"
}

val minecraftVersion = (findProperty("target_minecraft_version") as String?) ?: (property("minecraft_version") as String)
val loaderVersion = (findProperty("target_loader_version") as String?) ?: (property("loader_version") as String)
val needs1202TestShim = minecraftVersion in setOf("1.20.2", "1.20.3", "1.20.4", "1.20.5", "1.20.6")
val needs1205TestShim = minecraftVersion in setOf("1.20.5", "1.20.6")
val needs1202MainShim = minecraftVersion in setOf("1.20.2", "1.20.3", "1.20.4", "1.20.5", "1.20.6")
val needs1205MainShim = minecraftVersion in setOf("1.20.5", "1.20.6")
val archives_name: String by project
base {
    archivesName.set("$archives_name-common")
}

dependencies {
    val h2Jar = rootProject.file("libs/h2-2.2.220.jar")

    minecraft("com.mojang:minecraft:$minecraftVersion")
    mappings(loom.officialMojangMappings())
    compileOnly("net.fabricmc:fabric-loader:$loaderVersion")
    testCompileOnly("net.fabricmc:fabric-loader:$loaderVersion")

    compileOnly("org.slf4j:slf4j-api:2.0.7")
    testImplementation(files(h2Jar))
}

loom {
    accessWidenerPath.set(file("src/main/resources/todolist.accesswidener"))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    doFirst {
        source.files
            .filter { it.extension.equals("java", ignoreCase = true) && it.exists() }
            .forEach { javaFile ->
                val content = javaFile.readText(Charsets.UTF_8)
                if (content.startsWith('\uFEFF')) {
                    javaFile.writeText(content.substring(1), Charsets.UTF_8)
                }
            }
    }
}

val sourceSets = the<SourceSetContainer>()
val mainSourceSet = sourceSets["main"]
val testSourceSet = sourceSets["test"]
val generatedMainSourcesDir = layout.buildDirectory.dir("generated/sources/versionedMain/java").get().asFile
val generatedTestSourcesDir = layout.buildDirectory.dir("generated/sources/versionedTest/java").get().asFile

val prepareVersionedMainSources = tasks.register("prepareVersionedMainSources") {
    group = "build setup"
    description = "Copy main sources and inject version-specific Screen members into BaseTodoScreen."
    inputs.dir(layout.projectDirectory.dir("src/main/java"))
    inputs.dir(layout.projectDirectory.dir("src/main-versioned"))
    inputs.property("needs1202MainShim", needs1202MainShim)
    inputs.property("needs1205MainShim", needs1205MainShim)
    outputs.dir(generatedMainSourcesDir)

    doLast {
        val sourceDir = file("src/main/java")
        delete(generatedMainSourcesDir)
        generatedMainSourcesDir.mkdirs()
        sourceDir.copyRecursively(generatedMainSourcesDir, overwrite = true)

        // 版本覆盖源目录：与下方锚点注入并存的版本差异手法。
        // 约定 src/main-versioned/<tag>/java 目录内与主源码同路径的文件整体覆盖生成树，
        // tag 命中规则：mc1202 = 1.20.2~1.20.6，mc1205 = 1.20.5/1.20.6；按 tag 顺序依次覆盖。
        // 用于同一份源码无法同时通过 1.20.1 与 1.20.2+/1.20.5+ 编译的版本敏感小类
        // （材料配方边界、容器物品扫描、进度目录/标题收集器等），调用方保持版本无关。
        val mainOverlayTags = buildList {
            if (needs1202MainShim) add("mc1202")
            if (needs1205MainShim) add("mc1205")
        }
        for (tag in mainOverlayTags) {
            val overlayDir = file("src/main-versioned/$tag/java")
            if (overlayDir.exists()) {
                overlayDir.copyRecursively(generatedMainSourcesDir, overwrite = true)
            }
        }

        // BaseTodoScreen 的版本相关成员在生成阶段注入：
        // 1.20.2 起 Screen#render 默认实现会先画 renderBackground，必须覆盖为空实现避免覆盖界面内容；
        // 1.20.1 与 1.20.2+ 的 renderBackground/mouseScrolled 签名不同，因此按目标版本分别注入。
        val baseScreenFile = generatedMainSourcesDir.resolve("com/todolist/gui/BaseTodoScreen.java")
        var baseScreenContent = baseScreenFile.readText(Charsets.UTF_8)

        val backgroundMembers = if (needs1202MainShim) {
            """
            |    /**
            |     * 抑制原版默认背景（1.20.2+：Screen#render 第一行调用 renderBackground，
            |     * 不覆盖会叠加在界面自绘内容之上导致文字发灰）。
            |     */
            |    @Override
            |    public void renderBackground(net.minecraft.client.gui.GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            |    }
            |
            |    /**
            |     * 渲染原版标准屏幕背景（1.20.2+ 四参签名）。
            |     */
            |    public void renderVanillaBackground(net.minecraft.client.gui.GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            |        super.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
            |    }
            |
            |    /**
            |     * 按当前版本签名透传父类滚轮处理（1.20.2+ 四参签名）。
            |     */
            |    public boolean superMouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
            |        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
            |    }
            """.trimMargin()
        } else {
            """
            |    /**
            |     * 抑制原版默认背景（1.20.1：renderBackground 由原版在 render 之前调用）。
            |     */
            |    @Override
            |    public void renderBackground(net.minecraft.client.gui.GuiGraphics guiGraphics) {
            |    }
            |
            |    /**
            |     * 渲染原版标准屏幕背景（1.20.1 单参签名）。
            |     */
            |    public void renderVanillaBackground(net.minecraft.client.gui.GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            |        super.renderBackground(guiGraphics);
            |    }
            |
            |    /**
            |     * 按当前版本签名透传父类滚轮处理（1.20.1 三参签名）。
            |     */
            |    public boolean superMouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
            |        double amount = verticalAmount != 0 ? verticalAmount : horizontalAmount;
            |        return super.mouseScrolled(mouseX, mouseY, amount);
            |    }
            """.trimMargin()
        }
        val focusMembers = if (needs1205MainShim) {
            """
            |    /**
            |     * 按输入设备分流初始焦点（1.20.5+）：原版仅在最后输入为键盘时执行自动 Tab 初始焦点，
            |     * 且该逻辑会从当前焦点前进一位，手动聚焦会被推到下一个组件；
            |     * 鼠标输入时原版不设置初始焦点，需手动聚焦目标组件。
            |     */
            |    public void setInitialFocusOrDelegate(net.minecraft.client.gui.components.events.GuiEventListener target) {
            |        if (minecraft.getLastInputType().isKeyboard()) {
            |            return;
            |        }
            |        setFocused(target);
            |    }
            """.trimMargin()
        } else {
            """
            |    /**
            |     * 设置初始焦点（1.20.1~1.20.4）：无自动初始焦点机制，直接手动聚焦目标组件。
            |     */
            |    public void setInitialFocusOrDelegate(net.minecraft.client.gui.components.events.GuiEventListener target) {
            |        setFocused(target);
            |    }
            """.trimMargin()
        }
        val injectedMembers = backgroundMembers + "\n\n" + focusMembers

        val anchor = "// __VERSION_INJECTED_MEMBERS__\n" +
            "    public abstract void renderVanillaBackground(net.minecraft.client.gui.GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick);\n" +
            "\n" +
            "    public abstract boolean superMouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount);\n" +
            "\n" +
            "    public abstract void setInitialFocusOrDelegate(net.minecraft.client.gui.components.events.GuiEventListener target);"
        if (!baseScreenContent.contains(anchor)) {
            throw GradleException("BaseTodoScreen.java version-injection anchor not found; source layout changed?")
        }
        baseScreenContent = baseScreenContent.replace(anchor, injectedMembers)
        baseScreenFile.writeText(baseScreenContent, Charsets.UTF_8)
    }
}

mainSourceSet.java.setSrcDirs(listOf(generatedMainSourcesDir))
tasks.named(mainSourceSet.compileJavaTaskName) {
    dependsOn(prepareVersionedMainSources)
}
tasks.named("sourcesJar") {
    dependsOn(prepareVersionedMainSources)
}

val prepareVersionedTestSources = tasks.register("prepareVersionedTestSources") {
    group = "build setup"
    description = "Copy test sources and apply target-version constructor shims when needed."
    inputs.dir(layout.projectDirectory.dir("src/test/java"))
    inputs.dir(layout.projectDirectory.dir("src/test-versioned"))
    inputs.property("minecraftVersion", minecraftVersion)
    inputs.property("needs1202TestShim", needs1202TestShim)
    inputs.property("needs1205TestShim", needs1205TestShim)
    outputs.dir(generatedTestSourcesDir)

    doLast {
        val sourceDir = file("src/test/java")
        delete(generatedTestSourcesDir)
        generatedTestSourcesDir.mkdirs()
        sourceDir.copyRecursively(generatedTestSourcesDir, overwrite = true)

        // 版本覆盖测试目录：与主源码覆盖同规则（tag：mc1202 = 1.20.2~1.20.6，mc1205 = 1.20.5/1.20.6）。
        val testOverlayTags = buildList {
            if (needs1202TestShim) add("mc1202")
            if (needs1205TestShim) add("mc1205")
        }
        for (tag in testOverlayTags) {
            val overlayDir = file("src/test-versioned/$tag/java")
            if (overlayDir.exists()) {
                overlayDir.copyRecursively(generatedTestSourcesDir, overwrite = true)
            }
        }

        if (!needs1202TestShim) {
            return@doLast
        }

        val bootstrapTestFile = generatedTestSourcesDir.resolve("com/todolist/bootstrap/CommandBootstrapIntegrationTestMain.java")
        var bootstrapContent = bootstrapTestFile.readText(Charsets.UTF_8)
        if (!bootstrapContent.contains("import net.minecraft.server.level.ClientInformation;")) {
            bootstrapContent = bootstrapContent.replace(
                "import net.minecraft.server.level.ServerPlayer;",
                "import net.minecraft.server.level.ClientInformation;\nimport net.minecraft.server.level.ServerPlayer;"
            )
        }
        bootstrapContent = bootstrapContent.replace(
            "            super(null, null, null);",
            "            super(null, null, null, (ClientInformation) null);"
        )
        bootstrapTestFile.writeText(bootstrapContent, Charsets.UTF_8)

        val fakeClientConnectionFile = generatedTestSourcesDir.resolve("com/todolist/gui/testsupport/FakeClientConnection.java")
        var fakeClientConnectionContent = fakeClientConnectionFile.readText(Charsets.UTF_8)
        if (!fakeClientConnectionContent.contains("import net.minecraft.client.multiplayer.CommonListenerCookie;")) {
            fakeClientConnectionContent = fakeClientConnectionContent.replace(
                "import net.minecraft.client.multiplayer.ClientPacketListener;",
                "import net.minecraft.client.multiplayer.ClientPacketListener;\nimport net.minecraft.client.multiplayer.CommonListenerCookie;"
            )
        }
        fakeClientConnectionContent = fakeClientConnectionContent.replace(
            "        super((Minecraft) null, (Screen) null, (Connection) null, (ServerData) null, (GameProfile) null, (WorldSessionTelemetryManager) null);",
            "        super((Minecraft) null, (Connection) null, (CommonListenerCookie) null);"
        )
        fakeClientConnectionFile.writeText(fakeClientConnectionContent, Charsets.UTF_8)

        if (!needs1205TestShim) {
            return@doLast
        }

        // 1.20.5+ MinecraftServer 新增 getTickTimeLogger()/isTickTimeLoggingEnabled() 抽象方法，
        // 仅在生成阶段注入实现，保持 1.20.1~1.20.4 源码不受影响。
        val testServerAnchor = "    static class TestMinecraftServer extends MinecraftServer {"
        val testServerShim = """
            |    static class TestMinecraftServer extends MinecraftServer {
            |        @Override
            |        protected net.minecraft.util.debugchart.SampleLogger getTickTimeLogger() {
            |            return new net.minecraft.util.debugchart.SampleLogger() {
            |                @Override
            |                public void logFullSample(long[] values) {
            |                }
            |
            |                @Override
            |                public void logSample(long value) {
            |                }
            |
            |                @Override
            |                public void logPartialSample(long value, int percentile) {
            |                }
            |            };
            |        }
            |
            |        @Override
            |        public boolean isTickTimeLoggingEnabled() {
            |            return false;
            |        }
        """.trimMargin()
        if (!bootstrapContent.contains("isTickTimeLoggingEnabled")) {
            bootstrapContent = bootstrapContent.replace(testServerAnchor, testServerShim)
            bootstrapTestFile.writeText(bootstrapContent, Charsets.UTF_8)
        }

        // 1.20.5+ 按钮键盘激活会经 Minecraft.getInstance() 播放音效，
        // 在生成阶段把静态实例指向测试客户端，避免 1.20.1~1.20.4 测试行为变化。
        val guiSupportFile = generatedTestSourcesDir.resolve("com/todolist/gui/testsupport/GuiTestSupport.java")
        var guiSupportContent = guiSupportFile.readText(Charsets.UTF_8)
        val guiInstanceAnchor = "        minecraft.setTestOptions(options);\n        return minecraft;"
        val guiInstanceShim = """
            |        minecraft.setTestOptions(options);
            |        setStaticObjectField(Minecraft.class, "instance", minecraft);
            |        return minecraft;
        """.trimMargin()
        if (guiSupportContent.contains(guiInstanceAnchor)) {
            guiSupportContent = guiSupportContent.replace(guiInstanceAnchor, guiInstanceShim)
            guiSupportFile.writeText(guiSupportContent, Charsets.UTF_8)
        }
    }
}

testSourceSet.java.setSrcDirs(listOf(generatedTestSourcesDir))
tasks.named(testSourceSet.compileJavaTaskName) {
    dependsOn(prepareVersionedTestSources)
}

tasks.register<JavaExec>("commandSystemTest") {
    group = "verification"
    description = "Run the offline command system self-tests without external test frameworks."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.bootstrap.CommandSystemTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("guiSystemTest") {
    group = "verification"
    description = "Run the offline GUI self-tests without launching a real client."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.gui.GuiSystemTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("h2DiagnosticTest") {
    group = "verification"
    description = "Run the H2 M1-0 driver, temporary database, DDL, backup, and script diagnostics."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.storage.H2DiagnosticTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("storageBackendSelectionTest") {
    group = "verification"
    description = "Run the M1-A storage backend selection self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.storage.StorageBackendSelectionTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("h2SchemaInitializerTest") {
    group = "verification"
    description = "Run the M1-B H2 schema initializer self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.storage.H2SchemaInitializerTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("h2LegacyMigrationTest") {
    group = "verification"
    description = "Run the M1-C legacy NBT to H2 migration self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.storage.H2LegacyMigrationTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("h2StorageBackendIntegrationTest") {
    group = "verification"
    description = "Run the M1-D H2 storage backend integration self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.storage.H2StorageBackendIntegrationTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("h2StorageAvailabilityTest") {
    group = "verification"
    description = "Run the M1-E H2 storage availability self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.storage.H2StorageAvailabilityTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("h2CommandIntegrationTest") {
    group = "verification"
    description = "Run the M2 H2 command integration self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.bootstrap.CommandBootstrapH2IntegrationTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("h2MaintenanceBackupTest") {
    group = "verification"
    description = "Run the M3-A H2 maintenance lock and backup self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.storage.H2MaintenanceBackupTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("h2TaskQueryServiceTest") {
    group = "verification"
    description = "Run the M4-A H2 task query service self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.storage.H2TaskQueryServiceTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("networkRoundTripTest") {
    group = "verification"
    description = "Run the task/project network payload round-trip self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.network.TaskPacketsRoundTripTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("titleMarkupParserTest") {
    group = "verification"
    description = "Run the title item markup parser self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.task.TitleMarkupParserTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("taskTriggerTest") {
    group = "verification"
    description = "Run the task trigger entity and NBT round-trip self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.task.TaskTriggerTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("triggerTargetTest") {
    group = "verification"
    description = "Run the trigger target parsing, normalization and NBT subset matching self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.task.TriggerTargetTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("tagDisplayTest") {
    group = "verification"
    description = "Run the item tag display self-tests (friendly name inference, unbound tag fallbacks)."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.client.TagDisplayTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("taskImporterTest") {
    group = "verification"
    description = "Run the task JSON import format parsing and validation self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.importer.TaskImporterTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("taskImportPacketTest") {
    group = "verification"
    description = "Run the client-to-server task import packet integration self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.bootstrap.TaskImportPacketIntegrationTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("taskTriggerServiceTest") {
    group = "verification"
    description = "Run the five event-driven trigger engine semantics self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.trigger.TaskTriggerServiceTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("containerItemScannerTest") {
    group = "verification"
    description = "Run the container item contents scanning self-tests (per-version overlay)."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.trigger.ContainerItemScannerTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("advancementCatalogTest") {
    group = "verification"
    description = "Run the server-authoritative advancement catalog self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.client.AdvancementCatalogTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("materialRecipeTest") {
    group = "verification"
    description = "Run the material reverse-derivation recipe index and selector self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.material.MaterialRecipeTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("materialResolverTest") {
    group = "verification"
    description = "Run the material reverse-derivation resolver self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.material.MaterialResolverTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("materialTaskGeneratorTest") {
    group = "verification"
    description = "Run the material task generation self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.material.MaterialTaskGeneratorTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("materialPreviewStateTest") {
    group = "verification"
    description = "Run the material preview state self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.material.MaterialPreviewStateTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("materialPreviewLayoutTest") {
    group = "verification"
    description = "Run the material preview horizontal tree layout self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.material.MaterialPreviewLayoutTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("packetChunkingTest") {
    group = "verification"
    description = "Run the team task packet chunking roundtrip self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.network.TaskPacketChunkingTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("packetGuardsTest") {
    group = "verification"
    description = "Run the network packet read-guard self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.network.PacketGuardsTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.register<JavaExec>("permissionCenterTest") {
    group = "verification"
    description = "Run the permission center role x operation matrix self-tests."
    classpath = files(mainSourceSet.output, testSourceSet.output, mainSourceSet.compileClasspath, testSourceSet.compileClasspath)
    mainClass.set("com.todolist.permission.PermissionCenterTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.named("check").configure {
    dependsOn("commandSystemTest")
    dependsOn("networkRoundTripTest")
    dependsOn("guiSystemTest")
    dependsOn("h2DiagnosticTest")
    dependsOn("storageBackendSelectionTest")
    dependsOn("h2SchemaInitializerTest")
    dependsOn("h2LegacyMigrationTest")
    dependsOn("h2StorageBackendIntegrationTest")
    dependsOn("h2StorageAvailabilityTest")
    dependsOn("h2CommandIntegrationTest")
    dependsOn("h2MaintenanceBackupTest")
    dependsOn("h2TaskQueryServiceTest")
    dependsOn("titleMarkupParserTest")
    dependsOn("taskTriggerTest")
    dependsOn("taskImporterTest")
    dependsOn("taskImportPacketTest")
    dependsOn("taskTriggerServiceTest")
    dependsOn("containerItemScannerTest")
    dependsOn("triggerTargetTest")
    dependsOn("tagDisplayTest")
    dependsOn("advancementCatalogTest")
    dependsOn("materialRecipeTest")
    dependsOn("materialResolverTest")
    dependsOn("materialTaskGeneratorTest")
    dependsOn("materialPreviewStateTest")
    dependsOn("materialPreviewLayoutTest")
    dependsOn("packetChunkingTest")
    dependsOn("packetGuardsTest")
    dependsOn("permissionCenterTest")
}

tasks.withType<Test>().configureEach {
    enabled = false
}
