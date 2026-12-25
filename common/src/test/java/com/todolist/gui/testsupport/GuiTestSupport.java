package com.todolist.gui.testsupport;

import com.mojang.authlib.GameProfile;
import com.todolist.TodoListCommon;
import com.todolist.client.ClientBridge;
import com.todolist.client.ClientPlatformAdapter;
import com.todolist.config.ModConfig;
import com.todolist.platform.DataPathProvider;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.DetectedVersion;
import net.minecraft.SharedConstants;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.FormattedCharSequence;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Objects;
import java.util.UUID;
import com.mojang.blaze3d.platform.InputConstants;

/**
 * GUI 测试公共工具类，负责环境初始化、断言辅助和测试对象构造。
 */
public final class GuiTestSupport {
    private static final Unsafe UNSAFE = loadUnsafe();
    private static final Path TEST_GAME_DIR = createTestGameDir();
    private static final java.util.concurrent.atomic.AtomicLong TEST_CASE_NAMESPACE_COUNTER = new java.util.concurrent.atomic.AtomicLong();
    private static boolean bootstrapped;

    /**
     * 工具类不需要实例化。
     */
    private GuiTestSupport() {
    }

    /**
     * 使用 Unsafe 为目标对象写入 double 字段。
     *
     * @param owner 字段所属类型
     * @param target 目标对象
     * @param fieldName 字段名称
     * @param value 字段值
     */
    public static void setDoubleField(Class<?> owner, Object target, String fieldName, double value) {
        try {
            Field field = owner.getDeclaredField(fieldName);
            field.setAccessible(true);
            long offset = UNSAFE.objectFieldOffset(field);
            UNSAFE.putDouble(target, offset, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法写入 double 字段: " + fieldName, e);
        }
    }

    /**
     * 初始化 GUI 测试运行环境。
     */
    public static synchronized void bootstrapEnvironment() {
        if (bootstrapped) {
            return;
        }
        SharedConstants.setVersion(DetectedVersion.BUILT_IN);
        Bootstrap.bootStrap();
        bindBuiltInItemComponents();
        DataPathProvider.setGameDirSupplier(() -> TEST_GAME_DIR);
        bootstrapped = true;
    }

    /**
     * 26.1：ItemStack(Item, count) 要求 Item 的 Holder 已绑定组件。
     * 测试环境只执行 Bootstrap，不会走正式资源的组件绑定流程；
     * Item.components() 本身也依赖该绑定，故这里绑定空组件表即可满足构造需求。
     */
    private static void bindBuiltInItemComponents() {
        // ItemInstance.getMaxStackSize() 在组件缺失时回退为 1，ItemStackTemplate.create()
        // 的校验会把 count>1 的测试堆栈判为空；测试环境统一按 64 绑定。
        net.minecraft.core.component.DataComponentMap components =
                net.minecraft.core.component.DataComponentMap.builder()
                        .set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 64)
                        .build();
        for (net.minecraft.world.item.Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            net.minecraft.core.Holder.Reference<net.minecraft.world.item.Item> holder = item.builtInRegistryHolder();
            if (!holder.areComponentsBound()) {
                holder.bindComponents(components);
            }
        }
    }

    /**
     * 重置 GUI 测试状态并返回新的客户端操作记录器。
     * 存储后端保持 ModConfig 默认值（H2，生产唯一支持的存储模式），测试直接走 H2 嵌入式链路；
     * 每个用例开始前全量重置 H2 状态并失效历史连接缓存，避免上一用例数据泄入当前用例。
     *
     * @return 新的操作记录器
     */
    public static RecordingClientOps resetState() {
        bootstrapEnvironment();
        invokeTodoScreenAwaitSaveIdle();
        invokeGuiStorageLoaderIdle();
        com.todolist.storage.H2StorageBootstrap.resetAllForTests();
        com.todolist.storage.H2ConnectionProvider.invalidateReusableConnections();
        cleanTestGameDir();
        DataPathProvider.setGameDirSupplier(() -> TEST_GAME_DIR);
        // 每个用例使用独立存储命名空间：H2 同 URL 连接共享同一 MVStore 实例，
        // 已删除数据库文件的旧句柄仍可读出旧数据（Windows FILE_SHARE_DELETE 语义），
        // 按用例隔离命名空间可彻底避免上一用例数据泄入当前用例，迟到加载任务也会被 namespace 守卫拦下。
        DataPathProvider.setStorageNamespace("gui-case-" + TEST_CASE_NAMESPACE_COUNTER.incrementAndGet());
        setStaticObjectField(ModConfig.class, "instance", null);
        invokeTodoScreenReset();
        TodoListCommon.init();
        TodoListCommon.setProjectSyncInProgress(false);
        ClientPlatformAdapter.setHudRendererSupplier(() -> null);
        RecordingClientOps ops = new RecordingClientOps();
        ClientBridge.setOps(ops);
        // GUI 交互用例默认关闭“新增即自动保存”，避免异步保存回调覆盖用例内存态；
        // 自动保存行为由显式 setAutoSave(true) 的专门用例覆盖
        ModConfig.getInstance().setAutoSave(false);
        return ops;
    }

    /**
     * 反射调用 TodoScreenTestAccess 的加载线程排空方法，
     * 确保上一用例的 H2 异步加载任务（含静态缓存快照更新）全部完成后再重置静态状态。
     */
    private static void invokeGuiStorageLoaderIdle() {
        try {
            Class<?> accessClass = Class.forName("com.todolist.gui.TodoScreenTestAccess");
            java.lang.reflect.Method method = accessClass.getDeclaredMethod("awaitGuiStorageLoaderIdleForTest");
            method.setAccessible(true);
            method.invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("等待 H2 个人任务加载线程空闲失败", e);
        }
    }

    /**
     * 创建默认的假 Minecraft 客户端。
     *
     * @return 假客户端实例
     */
    public static FakeMinecraftClient createMinecraft() {
        return createMinecraft(UUID.fromString("00000000-0000-0000-0000-000000000001"), "gui-tester", false);
    }

    /**
     * 按指定玩家信息创建假 Minecraft 客户端。
     *
     * @param playerUuid 玩家 UUID
     * @param playerName 玩家名称
     * @param operator 是否为管理员
     * @return 假客户端实例
     */
    public static FakeMinecraftClient createMinecraft(UUID playerUuid, String playerName, boolean operator) {
        FakeMinecraftClient minecraft = allocate(FakeMinecraftClient.class);
        FakeFont font = new FakeFont();
        FakeClientPlayer player = FakeClientPlayer.create(playerUuid, playerName, operator);
        FakeClientConnection connection = FakeClientConnection.create();
        FakeGameNarrator narrator = FakeGameNarrator.create();
        FakeSoundManager soundManager = FakeSoundManager.create();
        Window window = allocate(Window.class);
        Options options = allocate(Options.class);
        setIntField(Window.class, window, "width", 320);
        setIntField(Window.class, window, "height", 240);
        setIntField(Window.class, window, "guiScaledWidth", 320);
        setIntField(Window.class, window, "guiScaledHeight", 240);
        setDoubleField(Window.class, window, "guiScale", 1.0D);
        // 真实事件路径（EditBox.onClick/keyPressed → Screen.hasShiftDown）会经
        // InputConstants.isKeyDown → GLFW.glfwGetKey(windowHandle, key) 查询按键状态；
        // 句柄为 0 会被 LWJGL Checks.check 视为空指针抛 NPE，故注入非零假句柄。
        // GLFW 未初始化时 glfwGetKey 在 C 层安全返回 RELEASE，不会真正使用该句柄。
        setLongField(Window.class, window, "handle", 1L);
        // 26.2：屏幕状态移入 Minecraft.gui（Gui）、F1 可见性移入 Gui.hud（Hud）；
        // fake 客户端注入替身实例，setScreen/isHidden 均走测试拦截语义。
        FakeGui gui = allocate(FakeGui.class);
        FakeHud hud = allocate(FakeHud.class);
        setObjectField(Gui.class, gui, "hud", hud);
        setObjectField(Minecraft.class, minecraft, "gui", gui);
        gui.bindOwner(minecraft);
        setObjectField(Minecraft.class, minecraft, "font", font);
        setObjectField(Minecraft.class, minecraft, "player", player);
        setObjectField(Minecraft.class, minecraft, "window", window);
        // 26.1：EditBox.setFocused 会经 Minecraft.onTextInputFocusChange 委托给
        // textInputManager；fake 客户端没有构造流程，需显式注入实例。
        // 26.3：TextInputManager 全部走 SDL 原生层（无 natives），换替身纯内存语义。
        setObjectField(Minecraft.class, minecraft, "textInputManager", new FakeTextInputManager());
        // 26.1：焦点切换会触发 keyboardHandler.resubmitLastPreeditEvent；
        // fake 客户端无真实 IME 状态，注入空实现避免 NPE。
        setObjectField(Minecraft.class, minecraft, "keyboardHandler", new NoopKeyboardHandler(minecraft));
        setObjectField(Minecraft.class, minecraft, "options", options);
        setObjectField(Minecraft.class, minecraft, "soundManager", soundManager);
        setStaticObjectField(Minecraft.class, "instance", minecraft);
        minecraft.setTestFont(font);
        minecraft.setTestPlayer(player);
        minecraft.setTestConnection(connection);
        minecraft.setTestNarrator(narrator);
        minecraft.setTestSoundManager(soundManager);
        minecraft.setTestWindow(window);
        minecraft.setTestOptions(options);
        minecraft.setTestLastInputType(InputType.KEYBOARD_TAB);
        return minecraft;
    }

    /**
     * 初始化指定测试界面。
     * TodoScreen 在 H2 后端下会异步加载个人任务：先对齐真实 Minecraft.setScreen 语义设置 minecraft.screen，
     * 再执行 init，保证 init 期间提交的异步加载回调在守卫（minecraft.screen == this）下正确应用；
     * 最后等待加载标志翻回 false 后再继续断言。
     *
     * @param minecraft 假客户端
     * @param screen 目标界面
     * @param width 界面宽度
     * @param height 界面高度
     */
    public static void initScreen(FakeMinecraftClient minecraft, Screen screen, int width, int height) {
        Objects.requireNonNull(minecraft, "minecraft");
        Objects.requireNonNull(screen, "screen");
        if (minecraft.getLastInputType() == null) {
            minecraft.setTestLastInputType(InputType.KEYBOARD_TAB);
        }
        if (screen instanceof com.todolist.gui.TodoScreen) {
            // 26.2 起 Minecraft 不再持有 screen 字段，当前屏已迁至 Gui.screen（FakeMinecraftClient.setScreen
            // 经 FakeGui 同步到该字段），与主代码守卫（minecraft.gui.screen() == this）读取位置一致
            minecraft.setScreen(screen);
        }
        // v1_26 覆盖：Screen 改为构造器内捕获 Minecraft.getInstance()（假客户端已注入 instance），
        // init 仅收宽高；此处不再传入 minecraft
        screen.init(width, height);
        awaitTodoScreenAsyncPersonalTasksLoad(screen);
    }

    /**
     * 等待 TodoScreen 的 H2 异步个人任务加载完成。
     * 假客户端的 execute 为同步执行，异步加载的完成标志即 personalTasksLoading 翻回 false。
     *
     * @param screen 初始化后的界面
     */
    private static void awaitTodoScreenAsyncPersonalTasksLoad(Screen screen) {
        if (!(screen instanceof com.todolist.gui.TodoScreen)) {
            return;
        }
        long deadline = System.currentTimeMillis() + 5_000L;
        while (System.currentTimeMillis() < deadline) {
            if (!Boolean.TRUE.equals(readField(com.todolist.gui.TodoScreen.class, screen, "personalTasksLoading"))) {
                return;
            }
            try {
                Thread.sleep(10L);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        throw new IllegalStateException("TodoScreen H2 异步个人任务加载在 5 秒内未完成");
    }

    /**
     * 创建假的在线玩家信息。
     *
     * @param uuid 玩家 UUID
     * @param name 玩家名称
     * @return 玩家信息对象
     */
    public static FakePlayerInfo createPlayerInfo(UUID uuid, String name) {
        return new FakePlayerInfo(new GameProfile(uuid, name));
    }

    /**
     * 断言两个值相等。
     *
     * @param expected 期望值
     * @param actual 实际值
     * @param message 失败提示
     */
    public static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " expected=" + expected + " actual=" + actual);
        }
    }

    /**
     * 断言条件为 true。
     *
     * @param condition 条件值
     * @param message 失败提示
     */
    public static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /**
     * 断言条件为 false。
     *
     * @param condition 条件值
     * @param message 失败提示
     */
    public static void assertFalse(boolean condition, String message) {
        if (condition) {
            throw new AssertionError(message);
        }
    }

    /**
     * 断言对象不为 null。
     *
     * @param value 目标对象
     * @param message 失败提示
     */
    public static void assertNotNull(Object value, String message) {
        if (value == null) {
            throw new AssertionError(message);
        }
    }

    /**
     * 断言对象为 null。
     *
     * @param value 目标对象
     * @param message 失败提示
     */
    public static void assertNull(Object value, String message) {
        if (value != null) {
            throw new AssertionError(message + " actual=" + value);
        }
    }

    /**
     * 运行一组 GUI 测试并输出分组日志。
     *
     * @param groupName 分组名称
     * @param action 测试动作
     */
    public static void runTestGroup(String groupName, Runnable action) {
        long startNs = System.nanoTime();
        System.out.println("[GUI][GROUP][RUN ] " + groupName);
        try {
            action.run();
            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
            System.out.println("[GUI][GROUP][PASS] " + groupName + " (" + durationMs + " ms)");
        } catch (Throwable throwable) {
            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
            System.out.println("[GUI][GROUP][FAIL] " + groupName + " (" + durationMs + " ms)");
            throw new IllegalStateException("GUI 测试分组执行失败: " + groupName, throwable);
        }
    }

    /**
     * 运行单个 GUI 测试用例并输出日志。
     *
     * @param caseName 用例名称
     * @param action 测试动作
     */
    public static void runTestCase(String caseName, Runnable action) {
        long startNs = System.nanoTime();
        System.out.println("[GUI][CASE ][RUN ] " + caseName);
        try {
            action.run();
            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
            System.out.println("[GUI][CASE ][PASS] " + caseName + " (" + durationMs + " ms)");
        } catch (AssertionError assertionError) {
            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
            System.out.println("[GUI][CASE ][FAIL] " + caseName + " (" + durationMs + " ms)");
            throw new AssertionError("GUI 测试断言失败: " + caseName + " -> " + assertionError.getMessage(), assertionError);
        } catch (Throwable throwable) {
            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
            System.out.println("[GUI][CASE ][FAIL] " + caseName + " (" + durationMs + " ms)");
            throw new IllegalStateException("GUI 测试用例执行失败: " + caseName, throwable);
        }
    }

    /**
     * 通过反射读取字段值。
     *
     * @param owner 字段所属类型
     * @param target 目标对象
     * @param fieldName 字段名称
     * @return 字段值
     */
    public static Object readField(Class<?> owner, Object target, String fieldName) {
        try {
            Field field = owner.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法读取字段: " + fieldName, e);
        }
    }

    /**
     * 使用 Unsafe 为目标对象写入 long 字段。
     *
     * @param owner 字段所属类型
     * @param target 目标对象
     * @param fieldName 字段名称
     * @param value 字段值
     */
    public static void setLongField(Class<?> owner, Object target, String fieldName, long value) {
        try {
            Field field = owner.getDeclaredField(fieldName);
            field.setAccessible(true);
            long offset = UNSAFE.objectFieldOffset(field);
            UNSAFE.putLong(target, offset, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法写入 long 字段: " + fieldName, e);
        }
    }

    /**
     * 使用 Unsafe 为目标对象写入 int 字段。
     *
     * @param owner 字段所属类型
     * @param target 目标对象
     * @param fieldName 字段名称
     * @param value 字段值
     */

    /**
     * Unsafe 写 boolean 字段（Unsafe.putInt 对 boolean 字段同样生效）。
     *
     * @param owner     字段所属类
     * @param target    目标实例
     * @param fieldName 字段名
     * @param value     值
     */
    public static void setBooleanField(Class<?> owner, Object target, String fieldName, boolean value) {
        try {
            java.lang.reflect.Field field = owner.getDeclaredField(fieldName);
            field.setAccessible(true);
            long offset = UNSAFE.objectFieldOffset(field);
            UNSAFE.putInt(target, offset, value ? 1 : 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法写入 boolean 字段: " + fieldName, e);
        }
    }

    public static void setIntField(Class<?> owner, Object target, String fieldName, int value) {
        try {
            Field field = owner.getDeclaredField(fieldName);
            field.setAccessible(true);
            long offset = UNSAFE.objectFieldOffset(field);
            UNSAFE.putInt(target, offset, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法写入 int 字段: " + fieldName, e);
        }
    }

    /**
     * 使用 Unsafe 创建未执行构造方法的实例。
     *
     * @param type 目标类型
     * @param <T> 类型参数
     * @return 新建实例
     */
    public static <T> T allocate(Class<T> type) {
        try {
            return type.cast(UNSAFE.allocateInstance(type));
        } catch (InstantiationException e) {
            throw new IllegalStateException("无法分配实例: " + type.getName(), e);
        }
    }

    /**
     * 使用 Unsafe 为目标对象写入引用字段。
     *
     * @param owner 字段所属类型
     * @param target 目标对象
     * @param fieldName 字段名称
     * @param value 字段值
     */
    static void setObjectField(Class<?> owner, Object target, String fieldName, Object value) {
        try {
            Field field = owner.getDeclaredField(fieldName);
            field.setAccessible(true);
            long offset = UNSAFE.objectFieldOffset(field);
            UNSAFE.putObject(target, offset, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法写入对象字段: " + fieldName, e);
        }
    }

    /**
     * 使用 Unsafe 写入静态对象字段。
     *
     * @param owner 字段所属类型
     * @param fieldName 字段名称
     * @param value 字段值
     */
    private static void setStaticObjectField(Class<?> owner, String fieldName, Object value) {
        try {
            Field field = owner.getDeclaredField(fieldName);
            field.setAccessible(true);
            Object base = UNSAFE.staticFieldBase(field);
            long offset = UNSAFE.staticFieldOffset(field);
            UNSAFE.putObject(base, offset, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法写入静态对象字段: " + fieldName, e);
        }
    }

    /**
     * 清空并重建 GUI 测试目录。
     */
    private static void cleanTestGameDir() {
        try {
            if (Files.exists(TEST_GAME_DIR)) {
                Files.walk(TEST_GAME_DIR)
                        .sorted(Comparator.reverseOrder())
                        .filter(path -> !path.equals(TEST_GAME_DIR))
                        .forEach(path -> {
                            try {
                                Files.deleteIfExists(path);
                            } catch (Exception e) {
                                throw new IllegalStateException("无法清理 GUI 测试目录中的文件: " + path, e);
                            }
                        });
            }
            Files.createDirectories(TEST_GAME_DIR.resolve("config"));
        } catch (Exception e) {
            throw new IllegalStateException("无法重置 GUI 测试目录", e);
        }
    }

    /**
     * 创建 GUI 测试专用目录。
     *
     * @return 测试目录路径
     */
    private static Path createTestGameDir() {
        try {
            Path dir = Files.createTempDirectory("todolist-gui-tests");
            Files.createDirectories(dir.resolve("config"));
            return dir;
        } catch (Exception e) {
            throw new IllegalStateException("无法创建 GUI 测试目录", e);
        }
    }

    /**
     * 读取 Unsafe 实例。
     *
     * @return Unsafe 实例
     */
    private static Unsafe loadUnsafe() {
        try {
            Field field = Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return (Unsafe) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法访问 Unsafe", e);
        }
    }

    /**
     * 反射调用 TodoScreenTestAccess 的静态重置方法。
     */
    private static void invokeTodoScreenReset() {
        try {
            Class<?> accessClass = Class.forName("com.todolist.gui.TodoScreenTestAccess");
            java.lang.reflect.Method method = accessClass.getDeclaredMethod("resetGuiStateForTest");
            method.setAccessible(true);
            method.invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("无法重置 TodoScreen 静态状态", e);
        }
    }

    /**
     * 反射调用 TodoScreenTestAccess 的保存执行器空闲等待方法，
     * 确保上一用例的后台保存全部落盘后再清理临时目录。
     */
    private static void invokeTodoScreenAwaitSaveIdle() {
        try {
            Class<?> accessClass = Class.forName("com.todolist.gui.TodoScreenTestAccess");
            java.lang.reflect.Method method = accessClass.getDeclaredMethod("awaitTaskSaveExecutorIdleForTest");
            method.setAccessible(true);
            method.invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("等待后台任务保存执行器空闲失败", e);
        }
    }

    /**
     * 构造测试用鼠标左键事件（无修饰键），供 1.21.9 输入事件签名下的 GUI 用例复用。
     *
     * @param x 事件 X 坐标
     * @param y 事件 Y 坐标
     * @return 鼠标左键事件实例
     */
    public static MouseButtonEvent mouseEvent(double x, double y) {
        // 26.3：输入层 GLFW→SDL 后鼠标按键编号从 0 基变 1 基（SDL_BUTTON_LEFT=1，
        // AbstractWidget.isValidClickButton 亦改为判定 button==1）。
        // 26.4：AbstractWidget.isMouseOver 新增输入设备判定（getLastInputType().isMouse()），
        // 直接派发鼠标事件前同步切换测试客户端输入类型，模拟真实点击前的鼠标输入态。
        Minecraft current = Minecraft.getInstance();
        if (current instanceof FakeMinecraftClient fake) {
            fake.setTestLastInputType(InputType.MOUSE);
        }
        return new MouseButtonEvent(x, y, new MouseButtonInfo(1, 0));
    }

    /**
     * 简化 GUI 测试所需文本测量行为的字体实现。
     */
    private static final class FakeFont extends Font {
        /**
         * 创建测试字体实例。
         */
        private FakeFont() {
            // 1.21.9：Font 构造器改为单参 Provider 接口（非函数式），以匿名实现提供空字形源。
            super(new Font.Provider() {
                @Override
                public GlyphSource glyphs(FontDescription description) {
                    return null;
                }

                @Override
                public EffectGlyph effect() {
                    return null;
                }
            });
        }

        /**
         * 计算普通字符串宽度。
         *
         * @param text 文本内容
         * @return 文本宽度
         */
        @Override
        public int width(String text) {
            return text == null ? 0 : text.length() * 6;
        }

        /**
         * 计算 FormattedText 的宽度。
         *
         * @param text 文本内容
         * @return 文本宽度
         */
        @Override
        public int width(FormattedText text) {
            return text == null ? 0 : width(text.getString(1048576));
        }

        /**
         * 计算 FormattedCharSequence 的宽度。
         *
         * @param text 文本内容
         * @return 文本宽度
         */
        @Override
        public int width(FormattedCharSequence text) {
            if (text == null) {
                return 0;
            }
            final int[] count = new int[] {0};
            text.accept((index, style, codePoint) -> {
                count[0]++;
                return true;
            });
            return count[0] * 6;
        }

        /**
         * 按宽度截取普通字符串。
         *
         * @param text 原始文本
         * @param maxWidth 最大宽度
         * @return 截取结果
         */
        @Override
        public String plainSubstrByWidth(String text, int maxWidth) {
            return plainSubstrByWidth(text, maxWidth, false);
        }

        /**
         * 按宽度从前向或反向截取普通字符串。
         *
         * @param text 原始文本
         * @param maxWidth 最大宽度
         * @param reverse 是否从末尾反向截取
         * @return 截取结果
         */
        @Override
        public String plainSubstrByWidth(String text, int maxWidth, boolean reverse) {
            if (text == null || maxWidth <= 0) {
                return "";
            }
            int maxChars = Math.max(0, maxWidth / 6);
            if (text.length() <= maxChars) {
                return text;
            }
            if (reverse) {
                return text.substring(text.length() - maxChars);
            }
            return text.substring(0, maxChars);
        }
    }

    /**
     * 26.1 测试用键盘处理器：屏蔽 pre-edit 重提交，避免 fake 客户端缺失输入状态。
     */
    private static final class NoopKeyboardHandler extends net.minecraft.client.KeyboardHandler {
        private NoopKeyboardHandler(net.minecraft.client.Minecraft minecraft) {
            super(minecraft);
        }

        @Override
        public void resubmitLastPreeditEvent(net.minecraft.client.gui.components.events.GuiEventListener listener) {
            // 测试环境没有真实 IME 状态，直接忽略。
        }
    }
}
