package com.todolist.gui;

import com.todolist.TodoListCommon;
import com.todolist.client.ClientBridge;
import com.todolist.config.ModConfig;
import com.todolist.gui.testsupport.FakeClientConnection;
import com.todolist.gui.testsupport.FakeMinecraftClient;
import com.todolist.gui.testsupport.GuiTestSupport;
import com.todolist.gui.testsupport.RecordingClientOps;
import com.todolist.project.Project;
import com.todolist.project.ProjectNameFormatter;
import com.todolist.storage.H2StorageBootstrap;
import com.todolist.task.Task;
import com.todolist.task.TaskTrigger;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import com.mojang.blaze3d.platform.InputConstants;

/**
 * TodoScreen GUI 离线自测入口。
 * 负责覆盖项目切换、任务编辑、保存语义以及 LAN/单人切换等关键回归场景。
 */
public final class TodoScreenTestMain {
    private static final UUID OWNER_ID = UUID.fromString("20000000-0000-0000-0000-000000000001");
    private static final UUID ALICE_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");
    private static final UUID BOB_ID = UUID.fromString("20000000-0000-0000-0000-000000000003");
    private static final UUID CHARLIE_ID = UUID.fromString("20000000-0000-0000-0000-000000000004");
    private static final UUID EXTERNAL_OWNER_ID = UUID.fromString("20000000-0000-0000-0000-000000000005");
    private static final UUID DAVID_ID = UUID.fromString("20000000-0000-0000-0000-000000000006");
    private static final UUID ERIN_ID = UUID.fromString("20000000-0000-0000-0000-000000000007");
    private static final UUID FRANK_ID = UUID.fromString("20000000-0000-0000-0000-000000000008");
    private static final UUID GRACE_ID = UUID.fromString("20000000-0000-0000-0000-000000000009");
    private static final UUID HEIDI_ID = UUID.fromString("20000000-0000-0000-0000-00000000000a");

    /**
     * 工具类不需要实例化。
     */
    private TodoScreenTestMain() {
    }

    /**
     * 为 TodoScreen 创建测试访问器。
     *
     * @param screen 目标界面
     * @return 测试访问器
     */
    private static TodoScreenTestAccess access(TodoScreen screen) {
        return TodoScreenTestAccess.of(screen);
    }


    /**
     * 串行执行 TodoScreen 的所有 GUI 回归测试。
     *
     * @param args 命令行参数，当前未使用
     */
    public static void main(String[] args) {
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldInitializeWithDefaultPersonalProject", TodoScreenTestMain::shouldInitializeWithDefaultPersonalProject);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldShowOnlyMyViewInPersonalSpaceUtf8", TodoScreenTestMain::shouldShowOnlyMyViewInPersonalSpaceUtf8);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldShowUnassignedAllAndMineViewsInTeamSpaceUtf8", TodoScreenTestMain::shouldShowUnassignedAllAndMineViewsInTeamSpaceUtf8);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldShowAllProjectTasksInTeamAllViewUtf8", TodoScreenTestMain::shouldShowAllProjectTasksInTeamAllViewUtf8);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldAllowMemberAddTaskInTeamAllViewWhenProjectSettingEnabledUtf8", TodoScreenTestMain::shouldAllowMemberAddTaskInTeamAllViewWhenProjectSettingEnabledUtf8);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldToggleActiveSectionWithoutChangingCurrentViewUtf8", TodoScreenTestMain::shouldToggleActiveSectionWithoutChangingCurrentViewUtf8);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldToggleCompletedSectionWithoutChangingCurrentViewUtf8", TodoScreenTestMain::shouldToggleCompletedSectionWithoutChangingCurrentViewUtf8);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepBottomActionButtonsCenteredAboveQuickAddUtf8", TodoScreenTestMain::shouldKeepBottomActionButtonsCenteredAboveQuickAddUtf8);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldBlurDetailInputsWhenClickingOutsideFieldsUtf8", TodoScreenTestMain::shouldBlurDetailInputsWhenClickingOutsideFieldsUtf8);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepTaskSelectionWhenClickingMaterialButtonUtf8", TodoScreenTestMain::shouldKeepTaskSelectionWhenClickingMaterialButtonUtf8);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldUseInlineThreeColumnLayoutOnLargeScreen", TodoScreenTestMain::shouldUseInlineThreeColumnLayoutOnLargeScreen);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldUseInlineDetailPanelOnMediumScreen", TodoScreenTestMain::shouldUseInlineDetailPanelOnMediumScreen);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldUseOverlayDetailPanelOnCompactScreen", TodoScreenTestMain::shouldUseOverlayDetailPanelOnCompactScreen);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldUseOverlaySidebarAndDetailPanelOnMinimalScreen", TodoScreenTestMain::shouldUseOverlaySidebarAndDetailPanelOnMinimalScreen);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldShowSpaceProjectAndViewInContentHeaderBreadcrumb", TodoScreenTestMain::shouldShowSpaceProjectAndViewInContentHeaderBreadcrumb);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldUseWiderSidebarAndReducedGapInInlineLayout", TodoScreenTestMain::shouldUseWiderSidebarAndReducedGapInInlineLayout);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldAnchorNotificationsToContentAreaWhenDetailDrawerVisible", TodoScreenTestMain::shouldAnchorNotificationsToContentAreaWhenDetailDrawerVisible);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldHideOverlayDetailPanelAfterDeletingSelectedTaskOnCompactScreen", TodoScreenTestMain::shouldHideOverlayDetailPanelAfterDeletingSelectedTaskOnCompactScreen);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepTaskWhenCancelingDeleteConfirmation", TodoScreenTestMain::shouldKeepTaskWhenCancelingDeleteConfirmation);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldPersistTaskDeletionImmediatelyAfterConfirmation", TodoScreenTestMain::shouldPersistTaskDeletionImmediatelyAfterConfirmation);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepCompletedTasksWhenCancelingClearConfirmation", TodoScreenTestMain::shouldKeepCompletedTasksWhenCancelingClearConfirmation);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldClearCompletedTasksOnlyInCurrentProjectAfterConfirmation", TodoScreenTestMain::shouldClearCompletedTasksOnlyInCurrentProjectAfterConfirmation);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldPersistClaimAndAbandonImmediatelyInTeamView", TodoScreenTestMain::shouldPersistClaimAndAbandonImmediatelyInTeamView);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldShowCompletionFeedbackForEachSequentialTeamToggle", TodoScreenTestMain::shouldShowCompletionFeedbackForEachSequentialTeamToggle);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldPersistPersonalTaskCompletionToggleImmediately", TodoScreenTestMain::shouldPersistPersonalTaskCompletionToggleImmediately);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldPersistTeamTaskCompletionToggleImmediately", TodoScreenTestMain::shouldPersistTeamTaskCompletionToggleImmediately);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldPersistParentSubtaskCompletionToggleImmediatelyInTeamView", TodoScreenTestMain::shouldPersistParentSubtaskCompletionToggleImmediatelyInTeamView);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldIgnoreStalePersonalTaskSaveCallback", TodoScreenTestMain::shouldIgnoreStalePersonalTaskSaveCallback);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldIgnoreStaleTeamTaskSaveCallback", TodoScreenTestMain::shouldIgnoreStaleTeamTaskSaveCallback);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldIgnoreOlderTeamSyncAfterNewerTeamSaveCompletes", TodoScreenTestMain::shouldIgnoreOlderTeamSyncAfterNewerTeamSaveCompletes);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDifferentiateClaimValidationMessageForSelfAndOthers", TodoScreenTestMain::shouldDifferentiateClaimValidationMessageForSelfAndOthers);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldClaimOnlyUnassignedDirectSubtasksFromParent", TodoScreenTestMain::shouldClaimOnlyUnassignedDirectSubtasksFromParent);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldClaimSubtasksEvenWhenParentHasStaleAssignee", TodoScreenTestMain::shouldClaimSubtasksEvenWhenParentHasStaleAssignee);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldHideParentTaskFromTeamUnassignedViewWhenAllSubtasksAssigned", TodoScreenTestMain::shouldHideParentTaskFromTeamUnassignedViewWhenAllSubtasksAssigned);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldShowParentTaskInTeamAssignedViewOnlyWhenAnyDirectSubtaskBelongsToMe", TodoScreenTestMain::shouldShowParentTaskInTeamAssignedViewOnlyWhenAnyDirectSubtaskBelongsToMe);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldShowCompletedSubtaskInTeamAssignedCompletedSection", TodoScreenTestMain::shouldShowCompletedSubtaskInTeamAssignedCompletedSection);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldOnlyTogglePlayerOwnedSubtasksInTeamAssignedView", TodoScreenTestMain::shouldOnlyTogglePlayerOwnedSubtasksInTeamAssignedView);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldOnlyAbandonPlayerOwnedSubtasksInTeamAssignedView", TodoScreenTestMain::shouldOnlyAbandonPlayerOwnedSubtasksInTeamAssignedView);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepTaskMutationsEffectiveAfterAssignFlowResync", TodoScreenTestMain::shouldKeepTaskMutationsEffectiveAfterAssignFlowResync);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldAssignOnlyUnassignedDirectSubtasksFromParent", TodoScreenTestMain::shouldAssignOnlyUnassignedDirectSubtasksFromParent);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldHideTeamActionButtonsInPersonalDetailDrawer", TodoScreenTestMain::shouldHideTeamActionButtonsInPersonalDetailDrawer);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldShowVerticalTeamActionButtonsInTeamDetailDrawer", TodoScreenTestMain::shouldShowVerticalTeamActionButtonsInTeamDetailDrawer);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldLayoutDetailDrawerCloseRowSeparately", TodoScreenTestMain::shouldLayoutDetailDrawerCloseRowSeparately);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldEnterDetailTitleEditModeAfterClickingTitle", TodoScreenTestMain::shouldEnterDetailTitleEditModeAfterClickingTitle);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldCloseOverlayDetailDrawerFromCloseButton", TodoScreenTestMain::shouldCloseOverlayDetailDrawerFromCloseButton);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepProjectActionButtonsPinnedAtSidebarBottom", TodoScreenTestMain::shouldKeepProjectActionButtonsPinnedAtSidebarBottom);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldShowProjectSearchPrefixDropdownInTeamSpace", TodoScreenTestMain::shouldShowProjectSearchPrefixDropdownInTeamSpace);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldApplyProjectSearchPrefixSuggestionAndPreserveNameQuery", TodoScreenTestMain::shouldApplyProjectSearchPrefixSuggestionAndPreserveNameQuery);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldReplaceUnknownProjectSearchPrefixWhenApplyingSuggestion", TodoScreenTestMain::shouldReplaceUnknownProjectSearchPrefixWhenApplyingSuggestion);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldFilterTeamProjectsByCreatedPrefix", TodoScreenTestMain::shouldFilterTeamProjectsByCreatedPrefix);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldFilterTeamProjectsByManagedPrefixAndName", TodoScreenTestMain::shouldFilterTeamProjectsByManagedPrefixAndName);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldFilterTeamProjectsByJoinedPrefix", TodoScreenTestMain::shouldFilterTeamProjectsByJoinedPrefix);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldTreatUnknownProjectSearchPrefixAsPlainNameQuery", TodoScreenTestMain::shouldTreatUnknownProjectSearchPrefixAsPlainNameQuery);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldHideProjectSearchPrefixDropdownOutsideTeamSpace", TodoScreenTestMain::shouldHideProjectSearchPrefixDropdownOutsideTeamSpace);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldShowApplyJoinButtonForNonMemberTeamProject", TodoScreenTestMain::shouldShowApplyJoinButtonForNonMemberTeamProject);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldUseViewLabelForReadOnlyTeamProjectMember", TodoScreenTestMain::shouldUseViewLabelForReadOnlyTeamProjectMember);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldSwitchProjectToTeamScopeAndSyncActiveProject", TodoScreenTestMain::shouldSwitchProjectToTeamScopeAndSyncActiveProject);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldHandleProjectLifecycleChanges", TodoScreenTestMain::shouldHandleProjectLifecycleChanges);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldEditSelectedTaskAndMarkUnsaved", TodoScreenTestMain::shouldEditSelectedTaskAndMarkUnsaved);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldAutoSaveDetailEditsWhenDetailFieldsBlur", TodoScreenTestMain::shouldAutoSaveDetailEditsWhenDetailFieldsBlur);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldAutoSaveDetailEditsWhenClosingScreen", TodoScreenTestMain::shouldAutoSaveDetailEditsWhenClosingScreen);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldMarkUnsavedAfterManualReorder", TodoScreenTestMain::shouldMarkUnsavedAfterManualReorder);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldRefreshPersonalVisibleOrderImmediatelyAfterManualReorder", TodoScreenTestMain::shouldRefreshPersonalVisibleOrderImmediatelyAfterManualReorder);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldRefreshSiblingSubtaskOrderImmediatelyAfterManualReorder", TodoScreenTestMain::shouldRefreshSiblingSubtaskOrderImmediatelyAfterManualReorder);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldRefreshTeamVisibleOrderImmediatelyAfterManualReorder", TodoScreenTestMain::shouldRefreshTeamVisibleOrderImmediatelyAfterManualReorder);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepTaskListScrollOffsetWhenSelectingTask", TodoScreenTestMain::shouldKeepTaskListScrollOffsetWhenSelectingTask);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepExpandedTaskListScrollOffsetWhenSelectingAnotherTask", TodoScreenTestMain::shouldKeepExpandedTaskListScrollOffsetWhenSelectingAnotherTask);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldMovePromotedTaskAheadOfLowerPriorities", TodoScreenTestMain::shouldMovePromotedTaskAheadOfLowerPriorities);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldMoveDemotedTaskBehindHigherPriorities", TodoScreenTestMain::shouldMoveDemotedTaskBehindHigherPriorities);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepManualOrderInsidePriorityBucketAfterPriorityChange", TodoScreenTestMain::shouldKeepManualOrderInsidePriorityBucketAfterPriorityChange);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldFilterTasksBySearchAndStatus", TodoScreenTestMain::shouldFilterTasksBySearchAndStatus);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldExpandParentWhenSearchMatchesSubtask", TodoScreenTestMain::shouldExpandParentWhenSearchMatchesSubtask);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldSelectSubtaskFromExpandedParentRows", TodoScreenTestMain::shouldSelectSubtaskFromExpandedParentRows);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldTrimLongParentTaskContextWithinDetailPanel", TodoScreenTestMain::shouldTrimLongParentTaskContextWithinDetailPanel);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldCreateSubtaskFromParentDetailAction", TodoScreenTestMain::shouldCreateSubtaskFromParentDetailAction);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepNewEmptySubtaskWhileAutoSaveRuns", TodoScreenTestMain::shouldKeepNewEmptySubtaskWhileAutoSaveRuns);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDiscardEmptySubtaskWhenDetailLosesFocus", TodoScreenTestMain::shouldDiscardEmptySubtaskWhenDetailLosesFocus);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDiscardEmptySubtaskWhenSelectingParentTask", TodoScreenTestMain::shouldDiscardEmptySubtaskWhenSelectingParentTask);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDiscardEmptySubtaskWhenSelectingAnotherTask", TodoScreenTestMain::shouldDiscardEmptySubtaskWhenSelectingAnotherTask);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDiscardEmptySubtaskWhenPressingEscape", TodoScreenTestMain::shouldDiscardEmptySubtaskWhenPressingEscape);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDiscardAutoSavedEmptySubtaskWhenPressingEscape", TodoScreenTestMain::shouldDiscardAutoSavedEmptySubtaskWhenPressingEscape);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDiscardEmptySubtaskBeforeSaving", TodoScreenTestMain::shouldDiscardEmptySubtaskBeforeSaving);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDiscardAutoSavedEmptySubtaskWhenClickingSaveButton", TodoScreenTestMain::shouldDiscardAutoSavedEmptySubtaskWhenClickingSaveButton);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDiscardEmptySubtaskWhenClickingCancel", TodoScreenTestMain::shouldDiscardEmptySubtaskWhenClickingCancel);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDiscardEmptySubtaskWhenClickingCancelButton", TodoScreenTestMain::shouldDiscardEmptySubtaskWhenClickingCancelButton);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDiscardAutoSavedEmptySubtaskWhenClickingCancelButton", TodoScreenTestMain::shouldDiscardAutoSavedEmptySubtaskWhenClickingCancelButton);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldUseH2CompletedCountWhenCompletedSectionCollapsed", TodoScreenTestMain::shouldUseH2CompletedCountWhenCompletedSectionCollapsed);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldAllowUncompleteCompletedTaskInPersonalView", TodoScreenTestMain::shouldAllowUncompleteCompletedTaskInPersonalView);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldShowUncompletedTaskInActiveSectionImmediately", TodoScreenTestMain::shouldShowUncompletedTaskInActiveSectionImmediately);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldAllowEnterAddWhileTaskSelected", TodoScreenTestMain::shouldAllowEnterAddWhileTaskSelected);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldUseClearInputHintsForQuickAddAndDetailFields", TodoScreenTestMain::shouldUseClearInputHintsForQuickAddAndDetailFields);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldSavePersonalTasksAndClearUnsavedState", TodoScreenTestMain::shouldSavePersonalTasksAndClearUnsavedState);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldSavePersonalTasksWhenClickingSaveButton", TodoScreenTestMain::shouldSavePersonalTasksWhenClickingSaveButton);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepPersonalTasksAfterSavingInPublishedLocalWorld", TodoScreenTestMain::shouldKeepPersonalTasksAfterSavingInPublishedLocalWorld);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepPersonalTasksAfterPublishedLocalWorldReentryFlow", TodoScreenTestMain::shouldKeepPersonalTasksAfterPublishedLocalWorldReentryFlow);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldSavePersonalAndTeamTasksWhenSavingFromTeamViewOnRemoteServer", TodoScreenTestMain::shouldSavePersonalAndTeamTasksWhenSavingFromTeamViewOnRemoteServer);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepPersonalAndTeamTasksAfterRemoteReconnectWhenSavingFromPersonalView", TodoScreenTestMain::shouldKeepPersonalAndTeamTasksAfterRemoteReconnectWhenSavingFromPersonalView);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldApplySyncedPersonalTasksToOpenGui", TodoScreenTestMain::shouldApplySyncedPersonalTasksToOpenGui);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldApplySyncedTeamTasksToOpenGui", TodoScreenTestMain::shouldApplySyncedTeamTasksToOpenGui);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldIgnoreTeamSyncWhileTeamChangesAreDirty", TodoScreenTestMain::shouldIgnoreTeamSyncWhileTeamChangesAreDirty);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldWaitForAuthoritativeTeamSyncAfterDirtySaveCompletes", TodoScreenTestMain::shouldWaitForAuthoritativeTeamSyncAfterDirtySaveCompletes);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDiscardUnsavedPersonalChangesOnClose", TodoScreenTestMain::shouldDiscardUnsavedPersonalChangesOnClose);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldRequestTeamSyncWhenClosingUnsavedTeamChanges", TodoScreenTestMain::shouldRequestTeamSyncWhenClosingUnsavedTeamChanges);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepInFlightTeamSaveWhenClosingScreen", TodoScreenTestMain::shouldKeepInFlightTeamSaveWhenClosingScreen);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDiscardPersonalChangesWhenClosingDuringTeamSave", TodoScreenTestMain::shouldDiscardPersonalChangesWhenClosingDuringTeamSave);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldDropDeferredTeamSyncWhenClosingDirtyTeamScreen", TodoScreenTestMain::shouldDropDeferredTeamSyncWhenClosingDirtyTeamScreen);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldClearTaskSaveInFlightWhenMinecraftMissing", TodoScreenTestMain::shouldClearTaskSaveInFlightWhenMinecraftMissing);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldShowNotificationWhenAddingWithoutProject", TodoScreenTestMain::shouldShowNotificationWhenAddingWithoutProject);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldOpenContextMenuAndApplyPriorityAction", TodoScreenTestMain::shouldOpenContextMenuAndApplyPriorityAction);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldCreateSubtaskFromParentContextMenuAction", TodoScreenTestMain::shouldCreateSubtaskFromParentContextMenuAction);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldClearTriggerFromContextMenu", TodoScreenTestMain::shouldClearTriggerFromContextMenu);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldSearchAndAssignPlayerFromAssignScreen", TodoScreenTestMain::shouldSearchAndAssignPlayerFromAssignScreen);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldListOfflineProjectMembersInAssignScreen", TodoScreenTestMain::shouldListOfflineProjectMembersInAssignScreen);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldClampAssignDialogScrollOffsetWhenMembersOverflow", TodoScreenTestMain::shouldClampAssignDialogScrollOffsetWhenMembersOverflow);
        GuiTestSupport.runTestCase("TodoScreenTestMain.shouldKeepAssignDialogCancelButtonInsideSmallScreen", TodoScreenTestMain::shouldKeepAssignDialogCancelButtonInsideSmallScreen);
    }

    /**
     * 验证界面初始化后会默认选中个人项目并同步激活项目状态。
     */
    private static void shouldInitializeWithDefaultPersonalProject() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        Project personalProject = createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);

        GuiTestSupport.assertEquals(personalProject.getId(), access(screen).getCurrentProjectForTest().getId(), "初始化后应选中默认个人项目");
        GuiTestSupport.assertEquals("PERSONAL", access(screen).getViewModeNameForTest(), "默认项目初始化后应保持个人视图");
        GuiTestSupport.assertEquals(personalProject.getId(), ops.getActiveProjectId(), "初始化后应记录当前激活项目");
        GuiTestSupport.assertEquals(personalProject.getId(), ops.getActiveProjectSyncCalls().get(0), "初始化后应向桥接层同步当前激活项目");
    }

    /**
     * 验证个人空间只显示“我的”任务视图。
     */
    private static void shouldShowOnlyMyViewInPersonalSpace() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);

        GuiTestSupport.assertEquals("PERSONAL", access(screen).getCurrentSpaceModeNameForTest(), "默认个人项目下应解析为个人空间");
        GuiTestSupport.assertEquals(List.of("MY"), access(screen).getVisibleTaskViewOptionNamesForTest(), "个人空间应只显示“我的”视图");
        GuiTestSupport.assertEquals("MY", access(screen).getCurrentTaskViewOptionNameForTest(), "个人空间当前视图应为“我的”");
    }

    /**
     * 验证团队空间会显示待分配、全部和我的三个任务视图。
     */
    private static void shouldShowUnassignedAllAndMineViewsInTeamSpace() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-dev", "Dev Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);

        GuiTestSupport.assertEquals("TEAM", access(screen).getCurrentSpaceModeNameForTest(), "切换团队项目后应解析为团队空间");
        GuiTestSupport.assertEquals(List.of("UNASSIGNED", "ALL", "MY"), access(screen).getVisibleTaskViewOptionNamesForTest(), "团队空间应显示三个团队视图");
        GuiTestSupport.assertEquals("UNASSIGNED", access(screen).getCurrentTaskViewOptionNameForTest(), "团队空间默认视图应为“待分配”");
    }

    /**
     * 验证切换已完成分组时不会影响当前空间和任务视图。
     */
    private static void shouldToggleCompletedSectionWithoutChangingCurrentView() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-dev", "Dev Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        String originalSpaceMode = access(screen).getCurrentSpaceModeNameForTest();
        String originalTaskView = access(screen).getCurrentTaskViewOptionNameForTest();

        GuiTestSupport.assertFalse(access(screen).isCompletedSectionExpandedForTest(), "默认情况下已完成分组应处于收起状态");

        access(screen).toggleCompletedSectionForTest();

        GuiTestSupport.assertTrue(access(screen).isCompletedSectionExpandedForTest(), "切换后已完成分组应展开");
        GuiTestSupport.assertEquals(originalSpaceMode, access(screen).getCurrentSpaceModeNameForTest(), "切换已完成分组不应改变当前空间");
        GuiTestSupport.assertEquals(originalTaskView, access(screen).getCurrentTaskViewOptionNameForTest(), "切换已完成分组不应改变当前任务视图");

        access(screen).toggleCompletedSectionForTest();

        GuiTestSupport.assertFalse(access(screen).isCompletedSectionExpandedForTest(), "再次切换后已完成分组应恢复收起");
        GuiTestSupport.assertEquals(originalTaskView, access(screen).getCurrentTaskViewOptionNameForTest(), "反复切换已完成分组也不应改变当前任务视图");
    }

    /**
     * 验证大窗口下主界面会采用三栏常驻布局。
     */
    private static void shouldUseInlineThreeColumnLayoutOnLargeScreen() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-layout-large", "Layout Large Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 480, 300);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Large Layout Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);

        GuiTestSupport.assertEquals("LARGE", access(screen).getResponsiveTierNameForTest(), "大窗口应命中 LARGE 档位");
        GuiTestSupport.assertFalse(access(screen).isProjectSidebarOverlayForTest(), "大窗口下项目侧栏不应进入覆盖模式");
        GuiTestSupport.assertFalse(access(screen).isDetailPanelOverlayForTest(), "大窗口下详情区不应进入覆盖模式");
        GuiTestSupport.assertTrue(access(screen).isProjectSidebarVisibleForTest(), "大窗口下项目侧栏应保持可见");
        GuiTestSupport.assertTrue(access(screen).isDetailPanelVisibleForTest(), "大窗口下详情区应保持可见");

        assertRectInsideScreen(access(screen).getProjectSidebarBoundsForTest(), 480, 300, "大窗口下项目侧栏边界应位于屏幕内");
        assertRectInsideScreen(access(screen).getContentAreaBoundsForTest(), 480, 300, "大窗口下主内容区边界应位于屏幕内");
        assertRectInsideScreen(access(screen).getDetailPanelBoundsForTest(), 480, 300, "大窗口下详情区边界应位于屏幕内");

        int[] sidebarBounds = access(screen).getProjectSidebarBoundsForTest();
        int[] contentBounds = access(screen).getContentAreaBoundsForTest();
        int[] detailBounds = access(screen).getDetailPanelBoundsForTest();
        GuiTestSupport.assertTrue(sidebarBounds[0] + sidebarBounds[2] <= contentBounds[0], "项目侧栏应位于主内容区左侧");
        GuiTestSupport.assertTrue(contentBounds[0] + contentBounds[2] <= detailBounds[0], "详情区应位于主内容区右侧");
    }

    /**
     * 验证中等窗口下主界面仍保持详情区常驻，但右侧宽度会比大窗口更紧凑。
     */
    private static void shouldUseInlineDetailPanelOnMediumScreen() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-layout-medium", "Layout Medium Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 420, 250);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Medium Layout Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);

        GuiTestSupport.assertEquals("MEDIUM", access(screen).getResponsiveTierNameForTest(), "中等窗口应命中 MEDIUM 档位");
        GuiTestSupport.assertFalse(access(screen).isProjectSidebarOverlayForTest(), "中等窗口下项目侧栏不应进入覆盖模式");
        GuiTestSupport.assertFalse(access(screen).isDetailPanelOverlayForTest(), "中等窗口下详情区仍应常驻");
        GuiTestSupport.assertTrue(access(screen).isDetailPanelVisibleForTest(), "中等窗口下选中任务后详情区应保持可见");

        assertRectInsideScreen(access(screen).getProjectSidebarBoundsForTest(), 420, 250, "中等窗口下项目侧栏边界应位于屏幕内");
        assertRectInsideScreen(access(screen).getContentAreaBoundsForTest(), 420, 250, "中等窗口下主内容区边界应位于屏幕内");
        assertRectInsideScreen(access(screen).getDetailPanelBoundsForTest(), 420, 250, "中等窗口下详情区边界应位于屏幕内");
    }

    /**
     * 验证紧凑窗口下右侧详情区改为覆盖式展示，但主列表仍保持在屏幕内。
     */
    private static void shouldUseOverlayDetailPanelOnCompactScreen() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-layout-compact", "Layout Compact Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 360, 220);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Compact Layout Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);

        GuiTestSupport.assertEquals("COMPACT", access(screen).getResponsiveTierNameForTest(), "紧凑窗口应命中 COMPACT 档位");
        GuiTestSupport.assertFalse(access(screen).isProjectSidebarOverlayForTest(), "紧凑窗口下项目侧栏仍应常驻");
        GuiTestSupport.assertTrue(access(screen).isDetailPanelOverlayForTest(), "紧凑窗口下详情区应进入覆盖模式");
        GuiTestSupport.assertTrue(access(screen).isProjectSidebarVisibleForTest(), "紧凑窗口下项目侧栏应保持可见");
        GuiTestSupport.assertTrue(access(screen).isDetailPanelVisibleForTest(), "选中任务后详情覆盖层应显示");

        assertRectInsideScreen(access(screen).getProjectSidebarBoundsForTest(), 360, 220, "紧凑窗口下项目侧栏边界应位于屏幕内");
        assertRectInsideScreen(access(screen).getContentAreaBoundsForTest(), 360, 220, "紧凑窗口下主内容区边界应位于屏幕内");
        assertRectInsideScreen(access(screen).getDetailPanelBoundsForTest(), 360, 220, "紧凑窗口下详情区边界应位于屏幕内");

        int[] contentBounds = access(screen).getContentAreaBoundsForTest();
        int[] detailBounds = access(screen).getDetailPanelBoundsForTest();
        GuiTestSupport.assertTrue(contentBounds[0] + contentBounds[2] > detailBounds[0], "覆盖式详情区应与主内容区发生水平覆盖，而不是继续压缩主内容区");
    }

    /**
     * 验证极小窗口下项目侧栏与详情区都切换为覆盖式，且仍可通过切换按钮访问项目区。
     */
    private static void shouldUseOverlaySidebarAndDetailPanelOnMinimalScreen() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-layout-minimal", "Layout Minimal Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 300, 190);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Minimal Layout Task");

        GuiTestSupport.assertEquals("MINIMAL", access(screen).getResponsiveTierNameForTest(), "极小窗口应命中 MINIMAL 档位");
        GuiTestSupport.assertTrue(access(screen).isProjectSidebarOverlayForTest(), "极小窗口下项目侧栏应进入覆盖模式");
        GuiTestSupport.assertTrue(access(screen).isDetailPanelOverlayForTest(), "极小窗口下详情区应进入覆盖模式");
        GuiTestSupport.assertFalse(access(screen).isProjectSidebarVisibleForTest(), "极小窗口初始化时项目侧栏覆盖层应默认收起");
        GuiTestSupport.assertFalse(access(screen).isDetailPanelVisibleForTest(), "未选中任务时极小窗口详情覆盖层应默认收起");
        GuiTestSupport.assertTrue(access(screen).isSidebarToggleButtonVisibleForTest(), "极小窗口下应提供项目侧栏切换按钮");

        access(screen).toggleSidebarOverlayForTest();

        GuiTestSupport.assertTrue(access(screen).isProjectSidebarVisibleForTest(), "点击切换后极小窗口项目侧栏覆盖层应显示");
        assertRectInsideScreen(access(screen).getProjectSidebarBoundsForTest(), 300, 190, "极小窗口下项目侧栏覆盖层边界应位于屏幕内");
        assertRectInsideScreen(access(screen).getContentAreaBoundsForTest(), 300, 190, "极小窗口下主内容区边界应位于屏幕内");

        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);

        GuiTestSupport.assertTrue(access(screen).isDetailPanelVisibleForTest(), "极小窗口选中任务后详情覆盖层应显示");
        assertRectInsideScreen(access(screen).getDetailPanelBoundsForTest(), 300, 190, "极小窗口下详情覆盖层边界应位于屏幕内");

        int[] contentBounds = access(screen).getContentAreaBoundsForTest();
        int[] sidebarBounds = access(screen).getProjectSidebarBoundsForTest();
        int[] detailBounds = access(screen).getDetailPanelBoundsForTest();
        GuiTestSupport.assertTrue(contentBounds[0] < sidebarBounds[0] + sidebarBounds[2], "极小窗口下项目侧栏应覆盖到主内容区之上");
        GuiTestSupport.assertTrue(contentBounds[0] + contentBounds[2] > detailBounds[0], "极小窗口下详情区应覆盖到主内容区之上");
    }

    /**
     * 验证内容区顶部面包屑会显示“空间/项目/视图”，并在无项目时降级为“空间/视图”。
     */
    private static void shouldShowSpaceProjectAndViewInContentHeaderBreadcrumb() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-breadcrumb", "面包屑项目");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();

        String expectedTeamSummary = Component.translatable("gui.todolist.scope.team").getString()
                + " / 面包屑项目 / "
                + Component.translatable("gui.todolist.header.view.all").getString();
        GuiTestSupport.assertEquals(expectedTeamSummary, access(screen).getContentHeaderSummaryTextForTest(), "团队项目应显示空间/项目/视图三段面包屑");

        access(screen).switchProjectForTest(null);
        String expectedPersonalSummary = Component.translatable("gui.todolist.scope.personal").getString()
                + " / "
                + Component.translatable("gui.todolist.header.view.mine").getString();
        GuiTestSupport.assertEquals(expectedPersonalSummary, access(screen).getContentHeaderSummaryTextForTest(), "无项目时面包屑应降级为空间/视图");
    }

    /**
     * 验证三栏常驻布局下项目栏宽度整体上调，并将栏间距减半。
     */
    private static void shouldUseWiderSidebarAndReducedGapInInlineLayout() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-layout-sidebar-gap", "Layout Sidebar Gap Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 480, 300);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Sidebar Gap Task");
        Task task = requireTaskByTitle(screen, "Sidebar Gap Task");
        access(screen).switchToTeamAllViewForTest();
        access(screen).selectTaskForTest(task);

        int[] sidebarBounds = access(screen).getProjectSidebarBoundsForTest();
        int[] contentBounds = access(screen).getContentAreaBoundsForTest();
        int[] detailBounds = access(screen).getDetailPanelBoundsForTest();
        int availableWidth = 480 - sidebarBounds[0] * 2;
        int legacyUpperBound = Math.min(156, Math.max(112, availableWidth / 3));
        int legacySidebarWidth = clampIntForTest(
                com.todolist.config.ModConfig.getInstance().getProjectSidebarWidth(),
                112,
                legacyUpperBound
        );

        int leftGap = contentBounds[0] - (sidebarBounds[0] + sidebarBounds[2]);
        int rightGap = detailBounds[0] - (contentBounds[0] + contentBounds[2]);
        GuiTestSupport.assertEquals(legacySidebarWidth + 12, sidebarBounds[2], "项目栏宽度应在旧规则基础上上调 12px");
        GuiTestSupport.assertEquals(5, leftGap, "大屏三栏左侧间距应减半至 5px");
        GuiTestSupport.assertEquals(5, rightGap, "大屏三栏右侧间距应减半至 5px");
    }

    /**
     * 验证详情抽屉显示时，通知锚点会固定在内容区右上角，避免与详情按钮重叠。
     */
    private static void shouldAnchorNotificationsToContentAreaWhenDetailDrawerVisible() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-notification-anchor", "Notification Anchor Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 480, 300);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Anchor Task");
        Task task = requireTaskByTitle(screen, "Anchor Task");
        access(screen).switchToTeamAllViewForTest();
        access(screen).selectTaskForTest(task);

        int[] contentBounds = access(screen).getContentAreaBoundsForTest();
        int[] claimBounds = access(screen).getClaimButtonBoundsForTest();
        TodoScreenLayoutSupport.LayoutRect contentRect = new TodoScreenLayoutSupport.LayoutRect(
                contentBounds[0],
                contentBounds[1],
                contentBounds[2],
                contentBounds[3]
        );
        int startX = TodoScreenNotificationSupport.resolveStartX(480, contentRect);
        int startY = TodoScreenNotificationSupport.resolveStartY(contentRect);

        GuiTestSupport.assertTrue(startX >= contentBounds[0] + TodoScreenNotificationSupport.BOX_MARGIN, "通知应锚定在内容区内部");
        GuiTestSupport.assertTrue(startY + TodoScreenNotificationSupport.BOX_HEIGHT <= claimBounds[1], "通知应位于详情按钮行上方，避免遮挡领取/放弃/指派操作");
        GuiTestSupport.assertEquals(contentBounds[1] + TodoScreenNotificationSupport.BOX_MARGIN, startY, "通知应从内容区顶部留白后开始绘制");
    }

    /**
     * 验证紧凑窗口下删除当前选中任务后，覆盖式详情区会一起收起，避免留下空抽屉。
     */
    private static void shouldHideOverlayDetailPanelAfterDeletingSelectedTaskOnCompactScreen() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-layout-compact-delete", "Layout Compact Delete Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 360, 220);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Compact Delete Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);

        GuiTestSupport.assertTrue(access(screen).isDetailPanelVisibleForTest(), "删除前紧凑窗口详情覆盖层应已显示");

        Screen confirmScreen = openDeleteTaskConfirmScreen(minecraft, screen, task);
        clickDialogButton(confirmScreen, 0);

        GuiTestSupport.assertFalse(access(screen).isDetailPanelVisibleForTest(), "删除选中任务后详情覆盖层应自动收起");
        GuiTestSupport.assertNull(access(screen).getSelectedTaskForTest(), "删除选中任务后不应残留选中项");
    }

    /**
     * 验证切换到团队项目后会更新当前项目与视图，并同步激活项目。
     */
    /**
     * 校验个人空间详情抽屉会隐藏团队操作按钮。
     */
    /**
     * 验证删除确认弹窗点击取消后不会误删任务，并会返回待办主界面。
     */
    private static void shouldKeepTaskWhenCancelingDeleteConfirmation() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Delete Confirm Cancel Task");
        Task task = requireTaskByTitle(screen, "Delete Confirm Cancel Task");
        access(screen).selectTaskForTest(task);

        Screen confirmScreen = openDeleteTaskConfirmScreen(minecraft, screen, task);
        clickDialogButton(confirmScreen, 1);

        GuiTestSupport.assertEquals(screen, minecraft.getLastScreen(), "取消删除后应返回待办主界面");
        GuiTestSupport.assertEquals(1, access(screen).getCurrentManagerTasksForTest().size(), "取消删除后任务不应被移除");
        GuiTestSupport.assertEquals(task.getId(), access(screen).getSelectedTaskForTest().getId(), "取消删除后原任务仍应保持选中");
    }

    /**
     * 验证删除确认后会立即持久化，不再要求额外点击保存按钮。
     */
    private static void shouldPersistTaskDeletionImmediatelyAfterConfirmation() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Delete Persist Task");
        Task task = requireTaskByTitle(screen, "Delete Persist Task");

        Screen confirmScreen = openDeleteTaskConfirmScreen(minecraft, screen, task);
        clickDialogButton(confirmScreen, 0);

        GuiTestSupport.assertEquals(screen, minecraft.getLastScreen(), "确认删除后应返回待办主界面");
        GuiTestSupport.assertEquals(0, access(screen).getCurrentManagerTasksForTest().size(), "确认删除后任务应立即从当前列表移除");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "确认删除后不应再残留未保存标记");
        GuiTestSupport.assertEquals(1, ops.getReplaceAllTaskCalls().size(), "确认删除后应立即同步个人任务整表");
        GuiTestSupport.assertEquals(0, ops.getReplaceAllTaskCalls().get(0).size(), "删除后同步的个人任务列表应为空");
        GuiTestSupport.assertEquals(0, ops.getReplaceTeamTaskCalls().size(), "个人视图删除不应触发团队任务同步");
    }

    /**
     * 验证取消“清理已完成”确认后，不会删除当前项目中的已完成任务。
     */
    private static void shouldKeepCompletedTasksWhenCancelingClearConfirmation() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Completed Task To Keep");
        Task task = requireTaskByTitle(screen, "Completed Task To Keep");
        task.setCompleted(true);
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());

        Screen confirmScreen = openClearCompletedConfirmScreen(minecraft, screen);
        clickDialogButton(confirmScreen, 1);

        GuiTestSupport.assertEquals(screen, minecraft.getLastScreen(), "取消清理后应返回待办主界面");
        GuiTestSupport.assertEquals(1, access(screen).getCurrentProjectTasksForTest().size(), "取消清理后当前项目中的已完成任务不应被删除");
        GuiTestSupport.assertEquals(task.getId(), access(screen).getCurrentProjectTasksForTest().get(0).getId(), "取消清理后原已完成任务应保留");
        GuiTestSupport.assertEquals(0, ops.getReplaceAllTaskCalls().size(), "取消清理后不应触发个人任务同步");
    }

    /**
     * 验证确认“清理已完成”后，只会删除当前项目中的已完成任务，并立即后台保存。
     */
    private static void shouldClearCompletedTasksOnlyInCurrentProjectAfterConfirmation() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        Project currentProject = createDefaultPersonalProject();
        createDefaultTeamProject();
        Project otherProject = createPersonalProject("personal-clean-other", "Other Personal");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Active Task");
        addTaskViaInput(screen, "Completed Task A");
        addTaskViaInput(screen, "Completed Task B");
        requireTaskByTitle(screen, "Completed Task A").setCompleted(true);
        requireTaskByTitle(screen, "Completed Task B").setCompleted(true);
        access(screen).switchProjectForTest(currentProject);

        access(screen).switchProjectForTest(otherProject);
        addTaskViaInput(screen, "Other Project Completed Task");
        requireTaskByTitle(screen, "Other Project Completed Task").setCompleted(true);
        access(screen).switchProjectForTest(currentProject);

        Screen confirmScreen = openClearCompletedConfirmScreen(minecraft, screen);
        clickDialogButton(confirmScreen, 0);

        GuiTestSupport.assertEquals(screen, minecraft.getLastScreen(), "确认清理后应返回待办主界面");
        GuiTestSupport.assertEquals(1, access(screen).getCurrentProjectTasksForTest().size(), "确认清理后当前项目应只保留未完成任务");
        GuiTestSupport.assertEquals("Active Task", access(screen).getCurrentProjectTasksForTest().get(0).getTitle(), "确认清理后当前项目未完成任务应保留");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "确认清理完成后不应残留未保存标记");
        GuiTestSupport.assertEquals(1, ops.getReplaceAllTaskCalls().size(), "确认清理后应立即同步个人任务整表");

        access(screen).switchProjectForTest(otherProject);
        GuiTestSupport.assertEquals(1, access(screen).getCurrentProjectTasksForTest().size(), "其他项目中的已完成任务不应被一起清理");
        GuiTestSupport.assertEquals("Other Project Completed Task", access(screen).getCurrentProjectTasksForTest().get(0).getTitle(), "其他项目任务应保持不变");
    }

    /**
     * 验证团队视图下领取/放弃任务后会立即持久化并清理未保存标记。
     */
    private static void shouldPersistClaimAndAbandonImmediatelyInTeamView() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-claim-abandon-persist", "Claim Abandon Persist Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        addTaskViaInput(screen, "Claim Persist Team Task");
        Task task = requireTaskByTitle(screen, "Claim Persist Team Task");
        access(screen).selectTaskForTest(task);

        int syncCallsBeforeClaim = ops.getReplaceTeamTaskCalls().size();
        access(screen).triggerClaimTaskForTest();
        Task claimedTask = requireTaskByTitle(screen, "Claim Persist Team Task");
        GuiTestSupport.assertEquals(OWNER_ID.toString(), claimedTask.getAssigneeUuid(), "领取后 assigneeUuid 应立即写入当前玩家");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeClaim + 1, ops.getReplaceTeamTaskCalls().size(), "领取后应后台同步团队任务整表");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "领取成功后不应残留未保存标记");

        int syncCallsBeforeAbandon = ops.getReplaceTeamTaskCalls().size();
        access(screen).selectTaskForTest(claimedTask);
        access(screen).triggerAbandonTaskForTest();
        Task abandonedTask = requireTaskByTitle(screen, "Claim Persist Team Task");
        GuiTestSupport.assertNull(abandonedTask.getAssigneeUuid(), "放弃后 assigneeUuid 应立即清空");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeAbandon + 1, ops.getReplaceTeamTaskCalls().size(), "放弃后应后台同步团队任务整表");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "放弃成功后不应残留未保存标记");
    }

    /**
     * 验证个人任务勾选完成/取消完成后也会立即持久化，避免后续界面刷新把旧完成态重新带回。
     */
    private static void shouldPersistPersonalTaskCompletionToggleImmediately() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        ModConfig.getInstance().setEnableSoundEffects(false);
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Complete Toggle Personal Task");

        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        int syncCallsBeforeComplete = ops.getReplaceAllTaskCalls().size();
        screen.mouseClicked(GuiTestSupport.mouseEvent(widget.getCheckboxCenterXForTest(), widget.getCheckboxCenterYForTest()), false);

        Task completedTask = requireTaskByTitle(screen, "Complete Toggle Personal Task");
        GuiTestSupport.assertTrue(completedTask.isCompleted(), "个人任务勾选完成后应立即写入已完成状态");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeComplete + 1, ops.getReplaceAllTaskCalls().size(), "个人任务勾选完成后应后台同步个人任务整表");
        GuiTestSupport.assertEquals(0, ops.getReplaceTeamTaskCalls().size(), "个人任务勾选完成不应触发团队任务同步");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "个人任务勾选完成后不应残留未保存标记");

        access(screen).toggleCompletedSectionForTest();
        widget = access(screen).getTaskListWidgetForTest();
        int syncCallsBeforeUncomplete = ops.getReplaceAllTaskCalls().size();
        screen.mouseClicked(GuiTestSupport.mouseEvent(widget.getCheckboxCenterXForTest(), widget.getCheckboxCenterYForTest()), false);

        Task reopenedTask = requireTaskByTitle(screen, "Complete Toggle Personal Task");
        GuiTestSupport.assertFalse(reopenedTask.isCompleted(), "个人任务取消完成后应立即恢复为未完成");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeUncomplete + 1, ops.getReplaceAllTaskCalls().size(), "个人任务取消完成后应后台同步个人任务整表");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "个人任务取消完成后不应残留未保存标记");

        List<Task> latestSyncedTasks = ops.getReplaceAllTaskCalls().get(ops.getReplaceAllTaskCalls().size() - 1);
        restoreTasksToManager(readPersonalTaskManager(screen), latestSyncedTasks);
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());

        Task restoredTask = requireTaskByTitle(screen, "Complete Toggle Personal Task");
        GuiTestSupport.assertFalse(restoredTask.isCompleted(), "后续界面刷新不应把旧完成态重新带回个人任务");
    }

    /**
     * 验证团队任务连续勾选完成时，每次都应触发成功通知与提示音。
     */
    private static void shouldShowCompletionFeedbackForEachSequentialTeamToggle() {
        GuiTestSupport.resetState();
        ModConfig.getInstance().setEnableSoundEffects(true);
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-complete-feedback", "Team Complete Feedback");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        addTaskViaInput(screen, "Feedback Team Task 1");
        addTaskViaInput(screen, "Feedback Team Task 2");

        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        screen.mouseClicked(GuiTestSupport.mouseEvent(widget.getCheckboxCenterXForTest(), widget.getCheckboxCenterYForTest()), false);

        GuiTestSupport.assertEquals(1, access(screen).getNotificationCountForTest(), "第一个团队任务完成后应新增一条通知");
        GuiTestSupport.assertEquals(
                Component.translatable("message.todolist.completed", "Feedback Team Task 1").getString(),
                access(screen).getLastNotificationTextForTest(),
                "第一个团队任务完成提示文案应匹配"
        );
        GuiTestSupport.assertEquals(1, minecraft.getPlayedSoundCount(), "第一个团队任务完成后应播放一次提示音");

        widget = access(screen).getTaskListWidgetForTest();
        screen.mouseClicked(GuiTestSupport.mouseEvent(widget.getCheckboxCenterXForTest(), widget.getCheckboxCenterYForTest()), false);

        GuiTestSupport.assertEquals(2, access(screen).getNotificationCountForTest(), "第二个团队任务完成后也应新增通知");
        GuiTestSupport.assertEquals(
                Component.translatable("message.todolist.completed", "Feedback Team Task 2").getString(),
                access(screen).getLastNotificationTextForTest(),
                "第二个团队任务完成提示文案应匹配"
        );
        GuiTestSupport.assertEquals(2, minecraft.getPlayedSoundCount(), "第二个团队任务完成后也应播放提示音");
    }

    /**
     * 验证团队任务勾选完成/取消完成后会立即持久化，避免后续实时操作把旧完成态重新带回界面。
     */
    private static void shouldPersistTeamTaskCompletionToggleImmediately() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        ModConfig.getInstance().setEnableSoundEffects(false);
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-complete-toggle-persist", "Complete Toggle Persist Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        addTaskViaInput(screen, "Complete Toggle Persist Task");

        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        int syncCallsBeforeComplete = ops.getReplaceTeamTaskCalls().size();
        screen.mouseClicked(GuiTestSupport.mouseEvent(widget.getCheckboxCenterXForTest(), widget.getCheckboxCenterYForTest()), false);

        Task completedTask = requireTaskByTitle(screen, "Complete Toggle Persist Task");
        GuiTestSupport.assertTrue(completedTask.isCompleted(), "团队任务勾选完成后应立即写入已完成状态");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeComplete + 1, ops.getReplaceTeamTaskCalls().size(), "团队任务勾选完成后应后台同步团队任务整表");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "团队任务勾选完成后不应残留未保存标记");

        access(screen).toggleCompletedSectionForTest();
        widget = access(screen).getTaskListWidgetForTest();
        int syncCallsBeforeUncomplete = ops.getReplaceTeamTaskCalls().size();
        screen.mouseClicked(GuiTestSupport.mouseEvent(widget.getCheckboxCenterXForTest(), widget.getCheckboxCenterYForTest()), false);

        Task reopenedTask = requireTaskByTitle(screen, "Complete Toggle Persist Task");
        GuiTestSupport.assertFalse(reopenedTask.isCompleted(), "团队任务取消完成后应立即恢复为未完成");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeUncomplete + 1, ops.getReplaceTeamTaskCalls().size(), "团队任务取消完成后应后台同步团队任务整表");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "团队任务取消完成后不应残留未保存标记");

        List<Task> latestSyncedTasks = ops.getReplaceTeamTaskCalls().get(ops.getReplaceTeamTaskCalls().size() - 1);
        restoreTasksToManager(ops.getTeamTaskManager(), latestSyncedTasks);
        access(screen).switchProjectForTest(teamProject);

        Task restoredTask = requireTaskByTitle(screen, "Complete Toggle Persist Task");
        GuiTestSupport.assertFalse(restoredTask.isCompleted(), "后续实时操作触发的任务回推不应把旧完成态重新带回团队任务");
    }

    /**
     * 验证团队父任务点击复选框后，会批量切换直属子任务完成态并立即持久化。
     */
    private static void shouldPersistParentSubtaskCompletionToggleImmediatelyInTeamView() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        ModConfig.getInstance().setEnableSoundEffects(false);
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-parent-complete-toggle", "Parent Complete Toggle Team");

        Task parent = createTeamTask("Parent Complete Toggle Task", teamProject.getId(), false);
        Task childA = createSubtask("Parent Complete Toggle Child A", parent, 0L);
        Task childB = createSubtask("Parent Complete Toggle Child B", parent, 1L);
        childB.setCompleted(true);
        restoreTasksToManager(ops.getTeamTaskManager(), List.of(parent, childA, childB));

        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));
        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();

        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        int syncCallsBeforeComplete = ops.getReplaceTeamTaskCalls().size();
        screen.mouseClicked(GuiTestSupport.mouseEvent(widget.getCheckboxCenterXForTest(), widget.getCheckboxCenterYForTest()), false);

        GuiTestSupport.assertTrue(requireTaskByTitle(screen, "Parent Complete Toggle Child A").isCompleted(), "父任务勾选完成后应补齐未完成直属子任务");
        GuiTestSupport.assertTrue(requireTaskByTitle(screen, "Parent Complete Toggle Child B").isCompleted(), "父任务勾选完成后应保持已完成直属子任务");
        GuiTestSupport.assertTrue(requireTaskByTitle(screen, "Parent Complete Toggle Task").isCompleted(), "直属子任务全部完成后父任务应同步完成");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeComplete + 1, ops.getReplaceTeamTaskCalls().size(), "父任务勾选完成后应后台同步团队任务整表");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "父任务勾选完成后不应残留未保存标记");

        access(screen).toggleCompletedSectionForTest();
        widget = access(screen).getTaskListWidgetForTest();
        int syncCallsBeforeUncomplete = ops.getReplaceTeamTaskCalls().size();
        screen.mouseClicked(GuiTestSupport.mouseEvent(widget.getCheckboxCenterXForTest(), widget.getCheckboxCenterYForTest()), false);

        GuiTestSupport.assertFalse(requireTaskByTitle(screen, "Parent Complete Toggle Child A").isCompleted(), "父任务取消完成后应批量恢复直属子任务为未完成");
        GuiTestSupport.assertFalse(requireTaskByTitle(screen, "Parent Complete Toggle Child B").isCompleted(), "父任务取消完成后应批量恢复直属子任务为未完成");
        GuiTestSupport.assertFalse(requireTaskByTitle(screen, "Parent Complete Toggle Task").isCompleted(), "直属子任务恢复未完成后父任务也应同步恢复");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeUncomplete + 1, ops.getReplaceTeamTaskCalls().size(), "父任务取消完成后应再次后台同步团队任务整表");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "父任务取消完成后不应残留未保存标记");
    }

    /**
     * 验证个人任务旧版本后台保存完成时，不会把过期快照重新广播导致界面闪回。
     */
    private static void shouldIgnoreStalePersonalTaskSaveCallback() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Stale Personal Save Task");
        Task task = requireTaskByTitle(screen, "Stale Personal Save Task");
        Task staleSnapshotTask = copyTask(task);
        staleSnapshotTask.setCompleted(true);
        Task latestSnapshotTask = copyTask(task);
        latestSnapshotTask.setCompleted(false);
        TodoScreenTestAccess.setPersonalSaveVersionForTest(2L);

        access(screen).finishPersonalTaskSaveForTest(List.of(staleSnapshotTask), 1L);

        GuiTestSupport.assertEquals(0, ops.getReplaceAllTaskCalls().size(), "个人任务旧保存回调不应广播过期快照");
        GuiTestSupport.assertTrue(access(screen).hasUnsavedChangesForTest(), "个人任务旧保存回调不应清理新的未保存状态");

        access(screen).finishPersonalTaskSaveForTest(List.of(latestSnapshotTask), 2L);

        GuiTestSupport.assertEquals(1, ops.getReplaceAllTaskCalls().size(), "个人任务当前保存回调应广播最新快照");
        GuiTestSupport.assertFalse(ops.getReplaceAllTaskCalls().get(0).get(0).isCompleted(), "个人任务最终广播应保留最新完成状态");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "个人任务当前保存回调应清理未保存状态");
    }

    /**
     * 验证团队任务旧版本后台保存完成时，不会把过期快照重新广播导致界面闪回。
     */
    private static void shouldIgnoreStaleTeamTaskSaveCallback() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-stale-save", "Team Stale Save");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        addTaskViaInput(screen, "Stale Team Save Task");
        Task task = requireTaskByTitle(screen, "Stale Team Save Task");
        Task staleSnapshotTask = copyTask(task);
        staleSnapshotTask.setAssigneeUuid(OWNER_ID.toString());
        Task latestSnapshotTask = copyTask(task);
        latestSnapshotTask.setAssigneeUuid(null);
        TodoScreenTestAccess.setTeamSaveVersionForTest(2L);

        access(screen).finishTeamTaskSaveForTest(List.of(staleSnapshotTask), 1L);

        GuiTestSupport.assertEquals(0, ops.getReplaceTeamTaskCalls().size(), "团队任务旧保存回调不应广播过期快照");
        GuiTestSupport.assertTrue(access(screen).hasUnsavedChangesForTest(), "团队任务旧保存回调不应清理新的未保存状态");

        access(screen).finishTeamTaskSaveForTest(List.of(latestSnapshotTask), 2L);

        GuiTestSupport.assertEquals(1, ops.getReplaceTeamTaskCalls().size(), "团队任务当前保存回调应广播最新快照");
        GuiTestSupport.assertNull(ops.getReplaceTeamTaskCalls().get(0).get(0).getAssigneeUuid(), "团队任务最终广播应保留最新归属状态");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "团队任务当前保存回调应清理未保存状态");
    }

    /**
     * 验证较新的团队保存完成后，如果较旧服务端同步稍后到达，不会把界面闪回到旧状态。
     */
    private static void shouldIgnoreOlderTeamSyncAfterNewerTeamSaveCompletes() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        TodoScreenTestAccess.resetGuiStateForTest();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-late-old-sync", "Team Late Old Sync");
        restoreTasksToManager(ops.getTeamTaskManager(), List.of(createTeamTask("Late Old Sync Task", teamProject.getId(), false)));
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        minecraft.gui.setScreen(screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        Task task = requireTaskByTitle(screen, "Late Old Sync Task");
        access(screen).selectTaskForTest(task);

        access(screen).triggerClaimTaskForTest();
        waitForTaskSaveToFinish(screen);
        Task claimedSnapshot = copyTask(requireTaskByTitle(screen, "Late Old Sync Task"));
        GuiTestSupport.assertEquals(OWNER_ID.toString(), claimedSnapshot.getAssigneeUuid(), "领取后任务应归属当前玩家");

        access(screen).triggerAbandonTaskForTest();
        waitForTaskSaveToFinish(screen);
        Task abandonedSnapshot = requireTaskByTitle(screen, "Late Old Sync Task");
        GuiTestSupport.assertNull(abandonedSnapshot.getAssigneeUuid(), "放弃后任务应保持未领取状态");

        TodoScreen.applySyncedTeamTasks(minecraft, List.of(claimedSnapshot));

        Task afterOlderSync = requireTaskByTitle(screen, "Late Old Sync Task");
        GuiTestSupport.assertNull(afterOlderSync.getAssigneeUuid(), "较旧团队同步晚到时不应把放弃结果闪回为已领取");

        TodoScreen.applySyncedTeamTasks(minecraft, List.of(copyTask(abandonedSnapshot)));
        GuiTestSupport.assertNull(requireTaskByTitle(screen, "Late Old Sync Task").getAssigneeUuid(), "较新团队同步到达后仍应保持放弃结果");
    }

    /**
     * 验证重复领取提示会区分“自己已领取”和“他人已领取”。
     */
    private static void shouldDifferentiateClaimValidationMessageForSelfAndOthers() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-claim-validation", "Claim Validation Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        addTaskViaInput(screen, "Claim Validation Task");
        Task task = requireTaskByTitle(screen, "Claim Validation Task");

        task.setAssigneeUuid(OWNER_ID.toString());
        task.setAssigneeName("owner");
        access(screen).selectTaskForTest(task);
        int notificationCountBeforeSelf = access(screen).getNotificationCountForTest();
        int syncCallsBeforeSelf = ops.getReplaceTeamTaskCalls().size();
        access(screen).triggerClaimTaskForTest();
        GuiTestSupport.assertEquals(notificationCountBeforeSelf + 1, access(screen).getNotificationCountForTest(), "自己重复领取时应新增一条提示");
        GuiTestSupport.assertEquals(Component.translatable("message.todolist.already_assigned_to_me").getString(), access(screen).getLastNotificationTextForTest(), "自己重复领取提示文案应匹配");
        GuiTestSupport.assertEquals(syncCallsBeforeSelf, ops.getReplaceTeamTaskCalls().size(), "自己重复领取提示不应触发同步");

        task.setAssigneeUuid(ALICE_ID.toString());
        task.setAssigneeName("alice");
        access(screen).selectTaskForTest(task);
        int notificationCountBeforeOther = access(screen).getNotificationCountForTest();
        int syncCallsBeforeOther = ops.getReplaceTeamTaskCalls().size();
        access(screen).triggerClaimTaskForTest();
        GuiTestSupport.assertEquals(notificationCountBeforeOther + 1, access(screen).getNotificationCountForTest(), "他人已领取时应新增一条提示");
        GuiTestSupport.assertEquals(Component.translatable("message.todolist.already_assigned").getString(), access(screen).getLastNotificationTextForTest(), "他人已领取提示文案应匹配");
        GuiTestSupport.assertEquals(syncCallsBeforeOther, ops.getReplaceTeamTaskCalls().size(), "他人已领取提示不应触发同步");
    }

    /**
     * 验证团队父任务一键领取时，只会领取尚未分配的直属子任务。
     */
    private static void shouldClaimOnlyUnassignedDirectSubtasksFromParent() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-parent-claim-subtasks", "Parent Claim Subtasks Team");

        Task parent = createTeamTask("Claim Parent", teamProject.getId(), false);
        Task assignedChild = createSubtask("Claim Assigned Child", parent, 0L);
        assignedChild.setAssigneeUuid(ALICE_ID.toString());
        assignedChild.setAssigneeName("alice");
        Task unassignedChild = createSubtask("Claim Unassigned Child", parent, 1L);
        restoreTasksToManager(ops.getTeamTaskManager(), List.of(parent, assignedChild, unassignedChild));

        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));
        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).selectTaskForTest(requireTaskByTitle(screen, "Claim Parent"));

        GuiTestSupport.assertTrue(access(screen).isClaimButtonActiveForTest(), "仍存在未分配直属子任务时，父任务应允许一键领取");
        int syncCallsBeforeClaim = ops.getReplaceTeamTaskCalls().size();
        access(screen).triggerClaimTaskForTest();

        GuiTestSupport.assertEquals(ALICE_ID.toString(), requireTaskByTitle(screen, "Claim Assigned Child").getAssigneeUuid(), "一键领取不应覆盖已分配直属子任务");
        GuiTestSupport.assertEquals(OWNER_ID.toString(), requireTaskByTitle(screen, "Claim Unassigned Child").getAssigneeUuid(), "一键领取应补齐未分配直属子任务");
        GuiTestSupport.assertNull(requireTaskByTitle(screen, "Claim Parent").getAssigneeUuid(), "父任务自身不应写入领取人");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeClaim + 1, ops.getReplaceTeamTaskCalls().size(), "父任务一键领取后应同步团队任务整表");
        GuiTestSupport.assertFalse(access(screen).getFilteredTasksForTest().stream().map(Task::getTitle).toList().contains("Claim Parent"), "直属子任务全部完成领取后，父任务应从待分配视图移除");
    }

    /**
     * 验证父任务自身残留 assigneeUuid（旧叶子任务领取后添加子任务的场景）不应阻止一键领取未分配子任务。
     */
    private static void shouldClaimSubtasksEvenWhenParentHasStaleAssignee() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-parent-stale-assignee", "Stale Assignee Team");

        Task parent = createTeamTask("Stale Parent", teamProject.getId(), false);
        // 模拟旧数据：父任务自身残留了当前玩家的 assigneeUuid
        parent.setAssigneeUuid(OWNER_ID.toString());
        parent.setAssigneeName("owner");
        Task unassignedChildA = createSubtask("Stale Child A", parent, 0L);
        Task unassignedChildB = createSubtask("Stale Child B", parent, 1L);
        // createSubtask 会继承父任务 assigneeUuid，需显式清空以模拟未分配子任务
        unassignedChildA.setAssigneeUuid(null);
        unassignedChildA.setAssigneeName(null);
        unassignedChildB.setAssigneeUuid(null);
        unassignedChildB.setAssigneeName(null);
        restoreTasksToManager(ops.getTeamTaskManager(), List.of(parent, unassignedChildA, unassignedChildB));

        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));
        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).selectTaskForTest(requireTaskByTitle(screen, "Stale Parent"));

        GuiTestSupport.assertTrue(access(screen).isClaimButtonActiveForTest(), "父任务仍存在未分配子任务时，即使自身残留 assigneeUuid 也应允许一键领取");
        access(screen).triggerClaimTaskForTest();

        GuiTestSupport.assertEquals(OWNER_ID.toString(), requireTaskByTitle(screen, "Stale Child A").getAssigneeUuid(), "残留 assigneeUuid 不应阻止一键领取未分配子任务 A");
        GuiTestSupport.assertEquals(OWNER_ID.toString(), requireTaskByTitle(screen, "Stale Child B").getAssigneeUuid(), "残留 assigneeUuid 不应阻止一键领取未分配子任务 B");
        GuiTestSupport.assertEquals(Component.translatable("message.todolist.assigned_to_me").getString(), access(screen).getLastNotificationTextForTest(), "一键领取成功后应提示已分配给当前玩家");
    }

    /**
     * 验证当父任务直属子任务全部已指派后，父任务不应继续出现在团队待分配视图，也不应再允许直接领取或指派。
     */
    private static void shouldHideParentTaskFromTeamUnassignedViewWhenAllSubtasksAssigned() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-parent-assigned", "Parent Assigned Team");

        Task fullyAssignedParent = createTeamTask("Fully Assigned Parent", teamProject.getId(), false);
        Task fullyAssignedChildA = createSubtask("Fully Assigned Child A", fullyAssignedParent, 0L);
        fullyAssignedChildA.setAssigneeUuid(ALICE_ID.toString());
        fullyAssignedChildA.setAssigneeName("alice");
        Task fullyAssignedChildB = createSubtask("Fully Assigned Child B", fullyAssignedParent, 1L);
        fullyAssignedChildB.setAssigneeUuid(BOB_ID.toString());
        fullyAssignedChildB.setAssigneeName("bob");

        Task mixedParent = createTeamTask("Mixed Parent", teamProject.getId(), false);
        Task mixedAssignedChild = createSubtask("Mixed Assigned Child", mixedParent, 0L);
        mixedAssignedChild.setAssigneeUuid(ALICE_ID.toString());
        mixedAssignedChild.setAssigneeName("alice");
        Task mixedUnassignedChild = createSubtask("Mixed Unassigned Child", mixedParent, 1L);

        Task standaloneUnassigned = createTeamTask("Standalone Unassigned", teamProject.getId(), false);
        restoreTasksToManager(
                ops.getTeamTaskManager(),
                List.of(
                        fullyAssignedParent,
                        fullyAssignedChildA,
                        fullyAssignedChildB,
                        mixedParent,
                        mixedAssignedChild,
                        mixedUnassignedChild,
                        standaloneUnassigned
                )
        );

        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));
        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);

        GuiTestSupport.assertEquals("TEAM_UNASSIGNED", access(screen).getViewModeNameForTest(), "团队项目默认应进入待分配视图");
        List<String> filteredTitles = access(screen).getFilteredTasksForTest().stream().map(Task::getTitle).toList();
        GuiTestSupport.assertFalse(filteredTitles.contains("Fully Assigned Parent"), "直属子任务全部已指派后，父任务不应继续出现在待分配视图");
        GuiTestSupport.assertTrue(filteredTitles.contains("Mixed Parent"), "仍存在未指派子任务时，父任务应继续保留在待分配视图");
        GuiTestSupport.assertTrue(filteredTitles.contains("Standalone Unassigned"), "普通未指派父任务仍应保留在待分配视图");

        access(screen).selectTaskForTest(requireTaskByTitle(screen, "Fully Assigned Parent"));
        GuiTestSupport.assertFalse(access(screen).isClaimButtonActiveForTest(), "直属子任务全部已指派后，父任务不应再允许直接领取");
        GuiTestSupport.assertFalse(access(screen).isAssignOthersButtonActiveForTest(), "直属子任务全部已指派后，父任务不应再允许直接指派他人");

        int syncCallsBeforeClaim = ops.getReplaceTeamTaskCalls().size();
        access(screen).triggerClaimTaskForTest();
        Task parentAfterClaim = requireTaskByTitle(screen, "Fully Assigned Parent");
        GuiTestSupport.assertNull(parentAfterClaim.getAssigneeUuid(), "直属子任务全部已指派后，父任务不应再写入新的领取人");
        GuiTestSupport.assertEquals(syncCallsBeforeClaim, ops.getReplaceTeamTaskCalls().size(), "禁止领取的父任务不应触发团队整表同步");
    }

    /**
     * 验证团队“我的”视图只会保留与当前玩家存在直属子任务关联的父任务。
     */
    private static void shouldShowParentTaskInTeamAssignedViewOnlyWhenAnyDirectSubtaskBelongsToMe() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-parent-mine", "Parent Mine Team");

        Task mixedParent = createTeamTask("Mixed Parent", teamProject.getId(), false);
        Task myChild = createSubtask("My Child", mixedParent, 0L);
        myChild.setAssigneeUuid(OWNER_ID.toString());
        myChild.setAssigneeName("owner");
        Task aliceChild = createSubtask("Alice Child", mixedParent, 1L);
        aliceChild.setAssigneeUuid(ALICE_ID.toString());
        aliceChild.setAssigneeName("alice");

        Task othersOnlyParent = createTeamTask("Others Only Parent", teamProject.getId(), false);
        Task bobChild = createSubtask("Bob Child", othersOnlyParent, 0L);
        bobChild.setAssigneeUuid(BOB_ID.toString());
        bobChild.setAssigneeName("bob");

        Task directMine = createTeamTask("Direct Mine", teamProject.getId(), false);
        directMine.setAssigneeUuid(OWNER_ID.toString());
        directMine.setAssigneeName("owner");

        Task nobodyMine = createTeamTask("Nobody Mine", teamProject.getId(), false);
        restoreTasksToManager(
                ops.getTeamTaskManager(),
                List.of(mixedParent, myChild, aliceChild, othersOnlyParent, bobChild, directMine, nobodyMine)
        );

        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));
        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAssignedViewForTest();

        GuiTestSupport.assertEquals("TEAM_ASSIGNED", access(screen).getViewModeNameForTest(), "应已切换到团队我的视图");
        GuiTestSupport.assertEquals(
                List.of("Mixed Parent", "Direct Mine"),
                access(screen).getFilteredTasksForTest().stream().map(Task::getTitle).toList(),
                "团队我的视图应只保留直属子任务中存在我的任务的父任务，以及直接分配给我的普通任务"
        );
    }

    /**
     * 验证玩家在"我的"视图下完成子任务后，已完成区展示该子任务及其父任务上下文，
     * 且不会混入未完成子任务；同时验证玩家可以在已完成区回退子任务完成状态。
     */
    private static void shouldShowCompletedSubtaskInTeamAssignedCompletedSection() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-completed-subtask-mine", "Completed Subtask Mine Team");

        Task parent = createTeamTask("Completed Context Parent", teamProject.getId(), false);
        Task myChild = createSubtask("My Completed Child", parent, 0L);
        myChild.setAssigneeUuid(OWNER_ID.toString());
        myChild.setAssigneeName("owner");
        myChild.setCompleted(true);
        Task uncompletedSibling = createSubtask("Uncompleted Sibling", parent, 1L);
        restoreTasksToManager(ops.getTeamTaskManager(), List.of(parent, myChild, uncompletedSibling));

        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));
        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAssignedViewForTest();

        // 展开已完成区
        access(screen).toggleCompletedSectionForTest();
        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        List<String> snapshot = widget.getRowDebugSnapshotForTest();

        // 已完成区应包含父任务上下文和已完成的子任务
        String parentId = requireTaskByTitle(screen, "Completed Context Parent").getId();
        String myChildId = requireTaskByTitle(screen, "My Completed Child").getId();
        String siblingId = requireTaskByTitle(screen, "Uncompleted Sibling").getId();

        GuiTestSupport.assertTrue(
                snapshot.stream().anyMatch(s -> s.equals("TASK:" + parentId)),
                "已完成区应展示含有已完成子任务的父任务作为上下文条目"
        );
        GuiTestSupport.assertTrue(
                snapshot.stream().anyMatch(s -> s.equals("SUBTASK:" + myChildId)),
                "已完成区应展示玩家已完成的子任务"
        );
        GuiTestSupport.assertFalse(
                snapshot.stream().anyMatch(s -> s.contains(siblingId)),
                "已完成区不应展示未完成的兄弟子任务"
        );

        // 验证可以在已完成区回退子任务完成状态
        // 点击已完成子任务的勾选框（使用子任务特定的 X 坐标以考虑缩进）
        int checkboxX = widget.getCheckboxCenterXForTest(myChildId);
        int checkboxY = widget.getTaskRowCenterYForTest(myChildId);
        GuiTestSupport.assertTrue(checkboxY >= 0, "已完成子任务应在组件中可见可点击");
        screen.mouseClicked(GuiTestSupport.mouseEvent(checkboxX, checkboxY), false);
        waitForTaskSaveToFinish(screen);

        GuiTestSupport.assertFalse(
                requireTaskByTitle(screen, "My Completed Child").isCompleted(),
                "已完成区的子任务应能被回退为未完成"
        );
    }

    /**
     * 验证"我的"视图下切换父任务完成状态时，仅影响当前玩家领取的子任务，不影响其他玩家的子任务。
     */
    private static void shouldOnlyTogglePlayerOwnedSubtasksInTeamAssignedView() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-toggle-scoped", "Toggle Scoped Team");

        Task parent = createTeamTask("Toggle Scoped Parent", teamProject.getId(), false);
        Task myChild = createSubtask("My Child", parent, 0L);
        myChild.setAssigneeUuid(OWNER_ID.toString());
        myChild.setAssigneeName("owner");
        Task otherChild = createSubtask("Other Child", parent, 1L);
        otherChild.setAssigneeUuid("other-player-uuid");
        otherChild.setAssigneeName("other");
        restoreTasksToManager(ops.getTeamTaskManager(), List.of(parent, myChild, otherChild));

        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));
        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAssignedViewForTest();
        access(screen).selectTaskForTest(requireTaskByTitle(screen, "Toggle Scoped Parent"));

        // 点击父任务勾选框
        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        int checkboxX = widget.getCheckboxCenterXForTest(parent.getId());
        int checkboxY = widget.getTaskRowCenterYForTest(parent.getId());
        GuiTestSupport.assertTrue(checkboxY >= 0, "父任务应在组件中可见");
        screen.mouseClicked(GuiTestSupport.mouseEvent(checkboxX, checkboxY), false);
        waitForTaskSaveToFinish(screen);

        // 当前玩家的子任务应完成
        GuiTestSupport.assertTrue(
                requireTaskByTitle(screen, "My Child").isCompleted(),
                "我的视图下切换父任务应完成当前玩家领取的子任务"
        );
        // 其他玩家的子任务不应被影响
        GuiTestSupport.assertFalse(
                requireTaskByTitle(screen, "Other Child").isCompleted(),
                "我的视图下切换父任务不应影响其他玩家领取的子任务"
        );
    }

    /**
     * 验证"我的"视图下放弃父任务时，仅放弃当前玩家领取的子任务，不影响其他玩家的子任务。
     */
    private static void shouldOnlyAbandonPlayerOwnedSubtasksInTeamAssignedView() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-abandon-scoped", "Abandon Scoped Team");

        Task parent = createTeamTask("Abandon Scoped Parent", teamProject.getId(), false);
        Task myChild = createSubtask("My Abandon Child", parent, 0L);
        myChild.setAssigneeUuid(OWNER_ID.toString());
        myChild.setAssigneeName("owner");
        Task otherChild = createSubtask("Other Abandon Child", parent, 1L);
        otherChild.setAssigneeUuid("other-player-uuid");
        otherChild.setAssigneeName("other");
        restoreTasksToManager(ops.getTeamTaskManager(), List.of(parent, myChild, otherChild));

        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));
        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAssignedViewForTest();
        access(screen).selectTaskForTest(requireTaskByTitle(screen, "Abandon Scoped Parent"));

        // 触发放弃
        access(screen).triggerAbandonTaskForTest();
        waitForTaskSaveToFinish(screen);

        // 当前玩家的子任务应被放弃
        GuiTestSupport.assertNull(
                requireTaskByTitle(screen, "My Abandon Child").getAssigneeUuid(),
                "我的视图下放弃父任务应清空当前玩家子任务的指派"
        );
        // 其他玩家的子任务不应被影响
        GuiTestSupport.assertEquals(
                "other-player-uuid",
                requireTaskByTitle(screen, "Other Abandon Child").getAssigneeUuid(),
                "我的视图下放弃父任务不应影响其他玩家领取的子任务"
        );
    }

    /**
     * 验证“领取 -> 指派 -> 服务端回推 -> 放弃”链路中，后续操作仍会作用于任务管理器最新对象。
     */
    private static void shouldKeepTaskMutationsEffectiveAfterAssignFlowResync() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-assign-followup", "Assign Followup Team");
        teamProject.addMember(ALICE_ID.toString(), Project.ProjectRole.MEMBER, "alice");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        addTaskViaInput(screen, "Assign Followup Task");
        Task staleTaskRef = requireTaskByTitle(screen, "Assign Followup Task");
        access(screen).selectTaskForTest(staleTaskRef);
        access(screen).triggerClaimTaskForTest();
        Task claimedTask = requireTaskByTitle(screen, "Assign Followup Task");
        GuiTestSupport.assertEquals(OWNER_ID.toString(), claimedTask.getAssigneeUuid(), "领取后任务应先归当前玩家");
        waitForTaskSaveToFinish(screen);

        restoreTasksToManager(ops.getTeamTaskManager(), ops.getTeamTaskManager().getAllTasks());
        Screen assignScreen = access(screen).createAssignPlayerScreenForTest(staleTaskRef);
        ScreenDriver.init(minecraft, assignScreen);
        access(screen).setAssignPlayerSearchForTest(assignScreen, "ali");
        int syncCallsBeforeAssign = ops.getReplaceTeamTaskCalls().size();
        access(screen).clickAssignPlayerRowForTest(assignScreen, 0);
        Task assignedTask = requireTaskByTitle(screen, "Assign Followup Task");
        GuiTestSupport.assertEquals(ALICE_ID.toString(), assignedTask.getAssigneeUuid(), "指派后任务应归属被指派成员");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeAssign + 1, ops.getReplaceTeamTaskCalls().size(), "指派后应触发一次团队整表同步");

        restoreTasksToManager(ops.getTeamTaskManager(), ops.getTeamTaskManager().getAllTasks());
        access(screen).selectTaskForTest(staleTaskRef);
        int syncCallsBeforeAbandon = ops.getReplaceTeamTaskCalls().size();
        access(screen).triggerAbandonTaskForTest();
        Task abandonedTask = requireTaskByTitle(screen, "Assign Followup Task");
        GuiTestSupport.assertNull(abandonedTask.getAssigneeUuid(), "服务端回推后再次放弃应真正清空任务归属");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeAbandon + 1, ops.getReplaceTeamTaskCalls().size(), "放弃后应继续触发团队整表同步");
    }

    /**
     * 验证团队父任务一键指派时，只会把尚未分配的直属子任务指派给目标成员。
     */
    private static void shouldAssignOnlyUnassignedDirectSubtasksFromParent() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-parent-assign-subtasks", "Parent Assign Subtasks Team");
        teamProject.addMember(ALICE_ID.toString(), Project.ProjectRole.MEMBER, "alice");
        teamProject.addMember(BOB_ID.toString(), Project.ProjectRole.MEMBER, "bob");

        Task parent = createTeamTask("Assign Parent", teamProject.getId(), false);
        Task assignedChild = createSubtask("Assign Assigned Child", parent, 0L);
        assignedChild.setAssigneeUuid(BOB_ID.toString());
        assignedChild.setAssigneeName("bob");
        Task unassignedChild = createSubtask("Assign Unassigned Child", parent, 1L);
        restoreTasksToManager(ops.getTeamTaskManager(), List.of(parent, assignedChild, unassignedChild));

        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));
        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        Task parentTask = requireTaskByTitle(screen, "Assign Parent");
        access(screen).selectTaskForTest(parentTask);

        GuiTestSupport.assertTrue(access(screen).isAssignOthersButtonActiveForTest(), "仍存在未分配直属子任务时，父任务应允许一键指派");
        Screen assignScreen = access(screen).createAssignPlayerScreenForTest(parentTask);
        ScreenDriver.init(minecraft, assignScreen);
        access(screen).setAssignPlayerSearchForTest(assignScreen, "ali");
        int syncCallsBeforeAssign = ops.getReplaceTeamTaskCalls().size();
        access(screen).clickAssignPlayerRowForTest(assignScreen, 0);

        GuiTestSupport.assertEquals(BOB_ID.toString(), requireTaskByTitle(screen, "Assign Assigned Child").getAssigneeUuid(), "一键指派不应覆盖已分配直属子任务");
        GuiTestSupport.assertEquals(ALICE_ID.toString(), requireTaskByTitle(screen, "Assign Unassigned Child").getAssigneeUuid(), "一键指派应补齐未分配直属子任务");
        GuiTestSupport.assertNull(requireTaskByTitle(screen, "Assign Parent").getAssigneeUuid(), "父任务自身不应写入指派目标");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeAssign + 1, ops.getReplaceTeamTaskCalls().size(), "父任务一键指派后应同步团队任务整表");
    }

    private static void shouldHideTeamActionButtonsInPersonalDetailDrawer() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Personal Detail Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);

        GuiTestSupport.assertEquals("PERSONAL", access(screen).getCurrentSpaceModeNameForTest(), "个人项目下应保持个人空间语义");
        GuiTestSupport.assertFalse(access(screen).isClaimButtonVisibleForTest(), "个人空间详情抽屉不应显示领取按钮");
        GuiTestSupport.assertFalse(access(screen).isAbandonButtonVisibleForTest(), "个人空间详情抽屉不应显示放弃按钮");
        GuiTestSupport.assertFalse(access(screen).isAssignOthersButtonVisibleForTest(), "个人空间详情抽屉不应显示指派他人按钮");
    }

    /**
     * 校验团队空间详情抽屉会在标题框下方显示横向排列的团队操作按钮。
     */
    private static void shouldShowVerticalTeamActionButtonsInTeamDetailDrawer() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-detail-buttons", "Detail Buttons Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 480, 300);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Team Detail Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);

        GuiTestSupport.assertTrue(access(screen).isClaimButtonVisibleForTest(), "团队空间详情抽屉应显示领取按钮");
        GuiTestSupport.assertTrue(access(screen).isAbandonButtonVisibleForTest(), "团队空间详情抽屉应显示放弃按钮");
        GuiTestSupport.assertTrue(access(screen).isAssignOthersButtonVisibleForTest(), "团队空间详情抽屉应显示指派他人按钮");

        int[] claimBounds = access(screen).getClaimButtonBoundsForTest();
        int[] abandonBounds = access(screen).getAbandonButtonBoundsForTest();
        int[] assignBounds = access(screen).getAssignOthersButtonBoundsForTest();
        int[] titleBounds = access(screen).getDetailTitleFieldBoundsForTest();
        GuiTestSupport.assertTrue(claimBounds[1] >= titleBounds[1] + titleBounds[3], "团队按钮应位于标题框下方");
        GuiTestSupport.assertEquals(claimBounds[1], abandonBounds[1], "团队按钮应保持同一行纵向对齐");
        GuiTestSupport.assertEquals(abandonBounds[1], assignBounds[1], "团队按钮应保持同一行纵向对齐");
        GuiTestSupport.assertTrue(claimBounds[0] + claimBounds[2] <= abandonBounds[0], "放弃按钮应位于领取按钮右侧");
        GuiTestSupport.assertTrue(abandonBounds[0] + abandonBounds[2] <= assignBounds[0], "指派按钮应位于放弃按钮右侧");
        GuiTestSupport.assertEquals("领取", access(screen).getClaimButtonTextForTest(), "领取按钮应使用简短文案");
        GuiTestSupport.assertEquals("放弃", access(screen).getAbandonButtonTextForTest(), "放弃按钮应使用简短文案");
        GuiTestSupport.assertEquals("指派", access(screen).getAssignOthersButtonTextForTest(), "指派按钮应使用简短文案");
    }

    /**
     * 校验详情抽屉的关闭按钮会缩小并内嵌在标题行右侧。
     */
    private static void shouldLayoutDetailDrawerCloseRowSeparately() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-detail-layout", "Detail Layout Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 480, 300);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Detail Layout Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);

        int[] closeBounds = access(screen).getDetailCloseButtonBoundsForTest();
        int[] titleBounds = access(screen).getDetailTitleFieldBoundsForTest();
        assertRectInsideScreen(closeBounds, 480, 300, "详情抽屉关闭按钮应位于屏幕内");
        assertRectInsideScreen(titleBounds, 480, 300, "详情抽屉标题输入框应位于屏幕内");
        GuiTestSupport.assertTrue(closeBounds[0] >= titleBounds[0] + titleBounds[2], "关闭按钮应位于标题框右侧");
        GuiTestSupport.assertTrue(closeBounds[1] >= titleBounds[1], "关闭按钮应内嵌在标题行高度范围内");
        GuiTestSupport.assertTrue(closeBounds[1] + closeBounds[3] <= titleBounds[1] + titleBounds[3], "关闭按钮底边不应超出标题行");
        GuiTestSupport.assertEquals("×", access(screen).getDetailCloseButtonTextForTest(), "关闭按钮应使用乘号样式");
    }

    /**
     * 校验详情标题默认只读，点击后才进入编辑态。
     */
    private static void shouldEnterDetailTitleEditModeAfterClickingTitle() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Editable Detail Title");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);

        GuiTestSupport.assertFalse(access(screen).isDetailTitleEditableForTest(), "详情标题默认应处于只读态");

        access(screen).beginDetailTitleEditingForTest();

        GuiTestSupport.assertTrue(access(screen).isDetailTitleEditableForTest(), "点击标题后应进入可编辑状态");
        ScreenDriver.setText(access(screen).getTitleFieldForTest(), "Editable Detail Title Updated");
        GuiTestSupport.assertEquals("Editable Detail Title Updated", task.getTitle(), "编辑详情标题后应同步更新选中任务");
    }

    /**
     * 校验紧凑窗口下点击关闭按钮会收起覆盖式详情抽屉并清空选中项。
     */
    private static void shouldCloseOverlayDetailDrawerFromCloseButton() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-detail-close", "Detail Close Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 360, 220);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Overlay Close Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);

        GuiTestSupport.assertTrue(access(screen).isDetailPanelVisibleForTest(), "关闭前紧凑窗口详情抽屉应已显示");

        access(screen).clickDetailCloseButtonForTest();

        GuiTestSupport.assertFalse(access(screen).isDetailPanelVisibleForTest(), "点击关闭按钮后覆盖式详情抽屉应收起");
        GuiTestSupport.assertNull(access(screen).getSelectedTaskForTest(), "点击关闭按钮后不应保留选中任务");
    }

    /**
     * 校验项目搜索不会把底部操作按钮从侧栏底部挤走。
     */
    private static void shouldKeepProjectActionButtonsPinnedAtSidebarBottom() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        createPersonalProject("personal-alpha", "Alpha");
        createPersonalProject("personal-beta", "Beta");
        createPersonalProject("personal-gamma", "Gamma");

        int[] listBoundsBefore = access(screen).getProjectListBoundsForTest();
        int[] addBoundsBefore = access(screen).getAddProjectButtonBoundsForTest();
        int[] editBoundsBefore = access(screen).getEditProjectButtonBoundsForTest();
        int[] deleteBoundsBefore = access(screen).getDeleteProjectButtonBoundsForTest();

        ScreenDriver.setText(access(screen).getProjectSearchFieldForTest(), "zz-not-found");

        int[] listBoundsAfter = access(screen).getProjectListBoundsForTest();
        int[] addBoundsAfter = access(screen).getAddProjectButtonBoundsForTest();
        int[] editBoundsAfter = access(screen).getEditProjectButtonBoundsForTest();
        int[] deleteBoundsAfter = access(screen).getDeleteProjectButtonBoundsForTest();

        GuiTestSupport.assertEquals(addBoundsBefore[1], addBoundsAfter[1], "项目搜索后新增按钮应保持固定在侧栏底部");
        GuiTestSupport.assertEquals(editBoundsBefore[1], editBoundsAfter[1], "项目搜索后编辑按钮应保持固定在侧栏底部");
        GuiTestSupport.assertEquals(deleteBoundsBefore[1], deleteBoundsAfter[1], "项目搜索后删除按钮应保持固定在侧栏底部");
        GuiTestSupport.assertEquals(listBoundsBefore[1], listBoundsAfter[1], "项目搜索不应改变列表起始位置");
        GuiTestSupport.assertTrue(listBoundsAfter[1] + listBoundsAfter[3] <= addBoundsAfter[1], "项目列表滚动区不应覆盖底部操作按钮区");
    }

    /**
     * 校验非成员查看团队项目时会显示“申请加入”，并隐藏删除按钮。
     */
    /**
     * 验证团队空间聚焦项目搜索框后会显示前缀下拉提示。
     */
    private static void shouldShowProjectSearchPrefixDropdownInTeamSpace() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        Project defaultTeamProject = createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(defaultTeamProject);
        focusProjectSearchField(screen);

        GuiTestSupport.assertTrue(access(screen).isProjectSearchPrefixDropdownVisibleForTest(), "团队空间聚焦项目搜索框后应显示前缀下拉提示");
        GuiTestSupport.assertEquals(List.of("@me  我创建的项目", "@ma  我管理的项目", "@in  我加入的项目"),
                access(screen).getProjectSearchPrefixSuggestionTextsForTest(),
                "项目搜索前缀下拉应展示三条固定候选项");
    }

    /**
     * 验证点击项目搜索前缀候选项后会写入前缀并保留已有名称关键字。
     */
    private static void shouldApplyProjectSearchPrefixSuggestionAndPreserveNameQuery() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        Project defaultTeamProject = createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(defaultTeamProject);
        ScreenDriver.setText(access(screen).getProjectSearchFieldForTest(), "核心");
        focusProjectSearchField(screen);

        clickProjectSearchPrefixSuggestion(screen, 1);

        GuiTestSupport.assertEquals("@ma 核心", access(screen).getProjectSearchFieldForTest().getValue(), "点击 @ma 候选项后应保留已有名称关键字");
        GuiTestSupport.assertFalse(access(screen).isProjectSearchPrefixDropdownVisibleForTest(), "点击前缀候选项后下拉应自动关闭");
    }

    /**
     * 验证已有未知前缀时点击候选项会替换前缀，并保留原有名称关键字。
     */
    private static void shouldReplaceUnknownProjectSearchPrefixWhenApplyingSuggestion() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        Project defaultTeamProject = createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(defaultTeamProject);
        ScreenDriver.setText(access(screen).getProjectSearchFieldForTest(), "@mx 核心");
        focusProjectSearchField(screen);

        clickProjectSearchPrefixSuggestion(screen, 1);

        GuiTestSupport.assertEquals("@ma 核心", access(screen).getProjectSearchFieldForTest().getValue(), "未知前缀被建议项替换后应仅保留名称关键字");
        GuiTestSupport.assertFalse(access(screen).isProjectSearchPrefixDropdownVisibleForTest(), "替换未知前缀后下拉应自动关闭");
    }

    /**
     * 验证 @me 只会筛出我创建的团队项目。
     */
    private static void shouldFilterTeamProjectsByCreatedPrefix() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        Project defaultTeamProject = createDefaultTeamProject();
        Project createdProject = createTeamProject("team-owned-search", "Owned Search Team");
        createExternalTeamProject("team-external-search", "External Search Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(defaultTeamProject);
        ScreenDriver.setText(access(screen).getProjectSearchFieldForTest(), "@me");

        GuiTestSupport.assertTrue(access(screen).getVisibleProjectNamesForTest().contains(ProjectNameFormatter.toDisplayText(defaultTeamProject).getString()),
                "@me 应包含我创建的默认团队项目");
        GuiTestSupport.assertTrue(access(screen).getVisibleProjectNamesForTest().contains(ProjectNameFormatter.toDisplayText(createdProject).getString()),
                "@me 应包含我创建的普通团队项目");
        GuiTestSupport.assertFalse(access(screen).getVisibleProjectNamesForTest().contains("External Search Team"),
                "@me 不应包含他人创建的团队项目");
    }

    /**
     * 验证 @ma 支持按管理身份和项目名关键字组合筛选。
     */
    private static void shouldFilterTeamProjectsByManagedPrefixAndName() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        Project defaultTeamProject = createDefaultTeamProject();
        createTeamProject("team-managed-owned", "核心 自建");
        Project leadProject = createExternalTeamProject("team-managed-lead", "核心 管理");
        leadProject.addMember(OWNER_ID.toString(), Project.ProjectRole.LEAD, "owner");
        Project memberProject = createExternalTeamProject("team-managed-member", "核心 参与");
        memberProject.addMember(OWNER_ID.toString(), Project.ProjectRole.MEMBER, "owner");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(defaultTeamProject);
        ScreenDriver.setText(access(screen).getProjectSearchFieldForTest(), "@ma 核心");

        GuiTestSupport.assertTrue(access(screen).getVisibleProjectNamesForTest().contains("核心 自建"), "@ma 核心 应包含我创建且命中关键字的项目");
        GuiTestSupport.assertTrue(access(screen).getVisibleProjectNamesForTest().contains("核心 管理"), "@ma 核心 应包含我以组长身份管理的项目");
        GuiTestSupport.assertFalse(access(screen).getVisibleProjectNamesForTest().contains(ProjectNameFormatter.toDisplayText(memberProject).getString()),
                "@ma 核心 不应包含仅以普通成员加入的项目");
    }

    /**
     * 验证 @in 会筛出我已加入的全部团队项目。
     */
    private static void shouldFilterTeamProjectsByJoinedPrefix() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        Project defaultTeamProject = createDefaultTeamProject();
        Project memberProject = createExternalTeamProject("team-joined-member", "Joined Member Team");
        memberProject.addMember(OWNER_ID.toString(), Project.ProjectRole.MEMBER, "owner");
        Project leadProject = createExternalTeamProject("team-joined-lead", "Joined Lead Team");
        leadProject.addMember(OWNER_ID.toString(), Project.ProjectRole.LEAD, "owner");
        createExternalTeamProject("team-joined-outsider", "Joined Outsider Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(defaultTeamProject);
        ScreenDriver.setText(access(screen).getProjectSearchFieldForTest(), "@in");

        GuiTestSupport.assertTrue(access(screen).getVisibleProjectNamesForTest().contains(ProjectNameFormatter.toDisplayText(defaultTeamProject).getString()),
                "@in 应包含我已加入的默认团队项目");
        GuiTestSupport.assertTrue(access(screen).getVisibleProjectNamesForTest().contains(ProjectNameFormatter.toDisplayText(memberProject).getString()),
                "@in 应包含我以普通成员加入的项目");
        GuiTestSupport.assertTrue(access(screen).getVisibleProjectNamesForTest().contains(ProjectNameFormatter.toDisplayText(leadProject).getString()),
                "@in 应包含我以组长身份加入的项目");
        GuiTestSupport.assertFalse(access(screen).getVisibleProjectNamesForTest().contains("Joined Outsider Team"),
                "@in 不应包含我未加入的项目");
    }

    /**
     * 验证未知前缀会退化为普通项目名搜索，不触发角色筛选语义。
     */
    private static void shouldTreatUnknownProjectSearchPrefixAsPlainNameQuery() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        Project defaultTeamProject = createDefaultTeamProject();
        Project namedProject = createExternalTeamProject("team-unknown-prefix", "@mx 特殊项目");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(defaultTeamProject);
        ScreenDriver.setText(access(screen).getProjectSearchFieldForTest(), "@mx 特殊");

        GuiTestSupport.assertEquals(List.of(ProjectNameFormatter.toDisplayText(namedProject).getString()),
                access(screen).getVisibleProjectNamesForTest(),
                "未知前缀应退化为普通名称搜索");
    }

    /**
     * 验证个人空间不会显示团队项目搜索前缀下拉，且点击外部后会关闭下拉。
     */
    private static void shouldHideProjectSearchPrefixDropdownOutsideTeamSpace() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        Project personalProject = createDefaultPersonalProject();
        Project defaultTeamProject = createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(defaultTeamProject);
        focusProjectSearchField(screen);
        GuiTestSupport.assertTrue(access(screen).isProjectSearchPrefixDropdownVisibleForTest(), "团队空间下拉应先显示");

        int[] contentBounds = access(screen).getContentAreaBoundsForTest();
        screen.mouseClicked(GuiTestSupport.mouseEvent(contentBounds[0] + 8, contentBounds[1] + 8), false);
        GuiTestSupport.assertFalse(access(screen).isProjectSearchPrefixDropdownVisibleForTest(), "点击搜索框外部后应关闭前缀下拉");

        access(screen).switchProjectForTest(personalProject);
        focusProjectSearchField(screen);
        GuiTestSupport.assertFalse(access(screen).isProjectSearchPrefixDropdownVisibleForTest(), "个人空间不应显示团队项目搜索前缀下拉");
    }

    private static void shouldShowApplyJoinButtonForNonMemberTeamProject() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project outsiderProject = createExternalTeamProject("team-outsider", "Outsider Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(outsiderProject);

        GuiTestSupport.assertTrue(access(screen).isApplyJoinProjectButtonVisibleForTest(), "非成员团队项目应显示申请加入按钮");
        GuiTestSupport.assertFalse(access(screen).isDeleteProjectButtonVisibleForTest(), "非成员团队项目不应显示删除按钮");
    }

    /**
     * 校验普通成员进入团队项目时，编辑按钮文案会降级为“查看”。
     */
    private static void shouldUseViewLabelForReadOnlyTeamProjectMember() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project memberProject = createExternalTeamProject("team-member-readonly", "Readonly Team");
        memberProject.addMember(OWNER_ID.toString(), Project.ProjectRole.MEMBER, "owner");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(memberProject);

        GuiTestSupport.assertEquals("gui.todolist.project.view", access(screen).getEditProjectButtonTextForTest(), "普通成员进入团队项目时编辑按钮应降级为查看语义");
        GuiTestSupport.assertFalse(access(screen).isApplyJoinProjectButtonVisibleForTest(), "已加入团队项目后不应继续显示申请加入按钮");
        GuiTestSupport.assertTrue(access(screen).isDeleteProjectButtonVisibleForTest(), "已加入团队项目后应恢复删除按钮区域");
    }

    private static void shouldSwitchProjectToTeamScopeAndSyncActiveProject() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-dev", "Dev Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);

        GuiTestSupport.assertEquals(teamProject.getId(), access(screen).getCurrentProjectForTest().getId(), "切换后应选中团队项目");
        GuiTestSupport.assertEquals("TEAM_UNASSIGNED", access(screen).getViewModeNameForTest(), "切换到团队项目后应进入团队未分配视图");
        GuiTestSupport.assertEquals(teamProject.getId(), ops.getActiveProjectId(), "切换后应更新激活项目");
        GuiTestSupport.assertEquals(teamProject.getId(), ops.getActiveProjectSyncCalls().get(ops.getActiveProjectSyncCalls().size() - 1), "切换后应同步新的激活项目");
    }

    /**
     * 验证项目更新、删除与清空后，界面会自动回退到合适的项目与视图。
     */
    private static void shouldHandleProjectLifecycleChanges() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        Project defaultTeamProject = createDefaultTeamProject();
        Project teamProject = createTeamProject("team-dev", "Dev Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);

        Project updatedTeamProject = createTeamProject("team-dev", "Dev Team Updated");
        TodoListCommon.getProjectManager().updateProject(updatedTeamProject);
        GuiTestSupport.assertEquals(updatedTeamProject, access(screen).getCurrentProjectForTest(), "收到 UPDATED 事件后应替换为最新项目对象");

        TodoListCommon.getProjectManager().deleteProject(updatedTeamProject.getId());
        GuiTestSupport.assertEquals(defaultTeamProject.getId(), access(screen).getCurrentProjectForTest().getId(), "删除当前团队项目后应回退到默认团队项目");

        TodoListCommon.getProjectManager().clearAll();
        GuiTestSupport.assertNull(access(screen).getCurrentProjectForTest(), "收到 CLEARED 事件后应清空当前项目");
        GuiTestSupport.assertEquals("PERSONAL", access(screen).getViewModeNameForTest(), "项目清空后应回退到个人视图");
        GuiTestSupport.assertNull(ops.getActiveProjectId(), "项目清空后桥接层中的激活项目也应为空");

        Project personalProject = createDefaultPersonalProject();
        TodoListCommon.getProjectManager().addProject(personalProject);
        GuiTestSupport.assertEquals(personalProject.getId(), access(screen).getCurrentProjectForTest().getId(), "重新添加默认个人项目后应自动恢复选中");
    }

    /**
     * 验证编辑已选中的任务后，会即时更新任务内容并标记未保存状态。
     */
    private static void shouldEditSelectedTaskAndMarkUnsaved() {
        GuiTestSupport.resetState();
        ModConfig.getInstance().setAutoSave(false);
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Alpha");
        Task task = access(screen).getFilteredTasksForTest().get(0);

        access(screen).selectTaskForTest(task);
        ScreenDriver.setText(access(screen).getTitleFieldForTest(), "Alpha Updated");
        ScreenDriver.setText(access(screen).getTagFieldForTest(), "red,urgent");

        GuiTestSupport.assertEquals("Alpha Updated", task.getTitle(), "编辑任务标题后应更新当前任务");
        GuiTestSupport.assertEquals(2, task.getTags().size(), "编辑标签后应拆分为两个标签");
        GuiTestSupport.assertTrue(access(screen).hasUnsavedChangesForTest(), "编辑任务后应标记存在未保存改动");
        GuiTestSupport.assertTrue(TodoScreen.hasPersonalUnsavedChanges(), "编辑个人任务后应同步个人未保存标记");
    }

    /**
     * 验证开启 GUI 自动保存后，详情区输入框失焦会自动保存当前编辑结果。
     */
    private static void shouldAutoSaveDetailEditsWhenDetailFieldsBlur() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        ModConfig.getInstance().setAutoSave(true);
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Blur Save Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);
        access(screen).beginDetailTitleEditingForTest();
        ScreenDriver.setText(access(screen).getTitleFieldForTest(), "Blur Save Task Updated");

        int[] detailBounds = access(screen).getDetailPanelBoundsForTest();
        int[] titleBounds = access(screen).getDetailTitleFieldBoundsForTest();
        int[] descBounds = access(screen).getDescFieldBoundsForTest();
        int blankX = detailBounds[0] + 10;
        int blankY = Math.min(detailBounds[1] + detailBounds[3] - 10, titleBounds[1] + titleBounds[3] + 4);
        if (blankY >= descBounds[1]) {
            blankY = descBounds[1] - 4;
        }

        screen.mouseClicked(GuiTestSupport.mouseEvent(blankX, blankY), false);
        waitForTaskSaveToFinish(screen);

        GuiTestSupport.assertEquals("Blur Save Task Updated", task.getTitle(), "失焦后应保留当前编辑结果");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "失焦自动保存后不应残留未保存标记");
        GuiTestSupport.assertEquals(1, ops.getReplaceAllTaskCalls().size(), "详情输入框失焦后应自动保存个人任务");
    }

    /**
     * 验证开启 GUI 自动保存后，关闭界面前会先保存个人编辑结果，而不是直接丢弃。
     */
    private static void shouldAutoSaveDetailEditsWhenClosingScreen() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        ModConfig.getInstance().setAutoSave(true);
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Screen parent = ScreenDriver.createParentScreen("parent");
        TodoScreen screen = new TodoScreen(parent);

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Close Save Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);
        access(screen).beginDetailTitleEditingForTest();
        ScreenDriver.setText(access(screen).getTitleFieldForTest(), "Close Save Task Updated");

        screen.onClose();
        waitForTaskSaveToFinish(screen);

        GuiTestSupport.assertEquals(1, ops.getReplaceAllTaskCalls().size(), "关闭界面时应先自动保存个人任务");
        GuiTestSupport.assertEquals("Close Save Task Updated", ops.getReplaceAllTaskCalls().get(0).get(0).getTitle(), "关闭界面时应保存最新编辑结果");
        GuiTestSupport.assertFalse(TodoScreen.hasPersonalUnsavedChanges(), "关闭并自动保存后应清除个人未保存标记");
        GuiTestSupport.assertEquals(parent, minecraft.getLastScreen(), "自动保存完成后应返回父界面");
    }

    /**
     * 验证搜索与状态筛选可以共同作用，并返回预期任务。
     */
    /**
     * 验证手动拖拽排序后会标记未保存状态，并同步当前任务顺序。
     */
    private static void shouldMarkUnsavedAfterManualReorder() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Alpha");
        addTaskViaInput(screen, "Beta");
        addTaskViaInput(screen, "Gamma");
        access(screen).saveTasksForTest();
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "保存后应先清除未保存状态");

        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        Task gamma = access(screen).getFilteredTasksForTest().stream()
                .filter(task -> "Gamma".equals(task.getTitle()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("应能找到 Gamma 任务"));
        Task alpha = access(screen).getFilteredTasksForTest().stream()
                .filter(task -> "Alpha".equals(task.getTitle()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("应能找到 Alpha 任务"));
        widget.ensureVisible(gamma);
        int interactX = widget.getInteractXForTest();
        int startY = widget.getTaskRowCenterYForTest(gamma.getId());
        int targetY = widget.getTaskRowCenterYForTest(alpha.getId()) - widget.getTaskItemHeightForTest() / 2;

        screen.mouseClicked(GuiTestSupport.mouseEvent(interactX, startY), false);
        screen.mouseDragged(GuiTestSupport.mouseEvent(interactX, targetY), 0, targetY - startY);
        screen.mouseReleased(GuiTestSupport.mouseEvent(interactX, targetY));

        GuiTestSupport.assertTrue(access(screen).hasUnsavedChangesForTest(), "手动拖拽排序后应重新标记为未保存");
        GuiTestSupport.assertEquals(
                List.of("Gamma", "Alpha", "Beta"),
                access(screen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "手动拖拽排序后当前任务管理器应保留新的任务顺序"
        );
    }

    /**
     * 验证个人任务拖拽排序后，当前可见列表会立即刷新为最新顺序。
     */
    private static void shouldRefreshPersonalVisibleOrderImmediatelyAfterManualReorder() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Alpha");
        addTaskViaInput(screen, "Beta");
        addTaskViaInput(screen, "Gamma");
        access(screen).saveTasksForTest();
        waitForTaskSaveToFinish(screen);

        Task gamma = requireTaskByTitle(screen, "Gamma");
        Task alpha = requireTaskByTitle(screen, "Alpha");
        dragTaskBefore(screen, gamma, alpha);

        GuiTestSupport.assertEquals(
                List.of("Gamma", "Alpha", "Beta"),
                access(screen).getFilteredTasksForTest().stream().map(Task::getTitle).toList(),
                "个人任务拖拽释放后，当前可见列表应立即刷新为新的顺序"
        );
    }

    /**
     * 验证子任务拖拽排序后，会立即刷新同父级子任务顺序并同步父内排序号。
     */
    private static void shouldRefreshSiblingSubtaskOrderImmediatelyAfterManualReorder() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Top Alpha");
        addTaskViaInput(screen, "Parent Reorder");
        Task parent = requireTaskByTitle(screen, "Parent Reorder");
        Task topAlpha = requireTaskByTitle(screen, "Top Alpha");
        Task childA = createSubtask("Child A", parent, 0L);
        Task childB = createSubtask("Child B", parent, 1L);
        access(screen).addTaskToManagerForTest(childA);
        access(screen).addTaskToManagerForTest(childB);
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());
        access(screen).saveTasksForTest();
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "拖拽前应先处于已保存状态");

        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        screen.mouseClicked(GuiTestSupport.mouseEvent(widget.getExpandToggleCenterXForTest(parent.getId()), widget.getTaskRowCenterYForTest(parent.getId())), false);

        int interactX = widget.getInteractXForTest(childB.getId());
        int startY = widget.getTaskRowCenterYForTest(childB.getId());
        int targetY = widget.getTaskRowCenterYForTest(childA.getId()) - widget.getTaskItemHeightForTest() / 2;

        widget.armPendingTaskDrag(childB, "active", interactX, startY);
        screen.mouseDragged(GuiTestSupport.mouseEvent(interactX, targetY), 0, targetY - startY);
        GuiTestSupport.assertTrue(widget.isTaskDraggingForTest(), "拖拽子任务时应进入列表拖拽态");
        screen.mouseReleased(GuiTestSupport.mouseEvent(interactX, targetY));

        Task refreshedParent = requireTaskByTitle(screen, "Parent Reorder");
        Task refreshedTopAlpha = requireTaskByTitle(screen, "Top Alpha");
        Task refreshedChildA = requireTaskByTitle(screen, "Child A");
        Task refreshedChildB = requireTaskByTitle(screen, "Child B");
        GuiTestSupport.assertTrue(access(screen).hasUnsavedChangesForTest(), "拖拽子任务后应标记为未保存");
        GuiTestSupport.assertTrue(
                refreshedChildB.getSubtaskSortOrder() < refreshedChildA.getSubtaskSortOrder(),
                "拖拽子任务后应同步更新同父级子任务的父内排序号"
        );
        GuiTestSupport.assertEquals(
                List.of(
                        "HEADER:v 未完成（2）",
                        "TASK:" + topAlpha.getId(),
                        "TASK:" + refreshedParent.getId(),
                        "SUBTASK:" + refreshedChildB.getId(),
                        "SUBTASK:" + refreshedChildA.getId(),
                        "HEADER:> 已完成（0）"
                ),
                access(screen).getTaskListWidgetForTest().getRowDebugSnapshotForTest(),
                "拖拽子任务后当前列表应立即刷新为新的同父级顺序"
        );
        GuiTestSupport.assertEquals(topAlpha.getId(), refreshedTopAlpha.getId(), "顶层任务引用应保持稳定，避免与子任务排序混排");
    }

    /**
     * 验证团队任务拖拽排序后，当前可见列表会立即刷新为最新顺序。
     */
    private static void shouldRefreshTeamVisibleOrderImmediatelyAfterManualReorder() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-reorder-visible-refresh", "Team Reorder Visible Refresh");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        addTaskViaInput(screen, "Alpha");
        addTaskViaInput(screen, "Beta");
        addTaskViaInput(screen, "Gamma");
        access(screen).saveTasksForTest();
        waitForTaskSaveToFinish(screen);

        Task gamma = requireTaskByTitle(screen, "Gamma");
        Task alpha = requireTaskByTitle(screen, "Alpha");
        dragTaskBefore(screen, gamma, alpha);

        GuiTestSupport.assertEquals(
                List.of("Gamma", "Alpha", "Beta"),
                access(screen).getFilteredTasksForTest().stream().map(Task::getTitle).toList(),
                "团队任务拖拽释放后，当前可见列表应立即刷新为新的顺序"
        );
    }

    /**
     * 验证点击任务选中详情时，不会把任务列表滚动位置重置到顶部或底部。
     */
    private static void shouldKeepTaskListScrollOffsetWhenSelectingTask() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        for (int index = 0; index < 8; index++) {
            addTaskViaInput(screen, "Scroll Task " + index);
        }

        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        Task targetTask = requireTaskByTitle(screen, "Scroll Task 7");
        widget.ensureVisible(targetTask);
        int previousOffset = widget.getScrollOffsetForTest();
        GuiTestSupport.assertTrue(previousOffset > 0, "测试前应先滚动到非顶部位置");
        int clickX = widget.getInteractXForTest();
        int clickY = widget.getTaskRowCenterYForTest(targetTask.getId());

        screen.mouseClicked(GuiTestSupport.mouseEvent(clickX, clickY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(clickX, clickY));

        GuiTestSupport.assertEquals(previousOffset, access(screen).getTaskListWidgetForTest().getScrollOffsetForTest(), "点击任务后应保持原有滚动偏移");
        GuiTestSupport.assertEquals(targetTask.getId(), access(screen).getSelectedTaskForTest().getId(), "点击任务后仍应正确选中目标任务");
    }

    /**
     * 验证父任务展开后点击其他任务时，任务列表会保留原有滚动偏移。
     */
    private static void shouldKeepExpandedTaskListScrollOffsetWhenSelectingAnotherTask() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Anchor Task");
        addTaskViaInput(screen, "Expanded Parent");
        Task parent = requireTaskByTitle(screen, "Expanded Parent");
        for (int index = 0; index < 8; index++) {
            access(screen).addTaskToManagerForTest(createSubtask("Child " + index, parent, index));
        }
        for (int index = 0; index < 8; index++) {
            addTaskViaInput(screen, "Tail Task " + index);
        }
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());

        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        screen.mouseClicked(GuiTestSupport.mouseEvent(widget.getExpandToggleCenterXForTest(parent.getId()), widget.getTaskRowCenterYForTest(parent.getId())), false);

        Task targetTask = requireTaskByTitle(screen, "Tail Task 7");
        widget.ensureVisible(targetTask);
        int previousOffset = widget.getScrollOffsetForTest();
        GuiTestSupport.assertTrue(previousOffset > 0, "展开父任务后测试前应先滚动到非顶部位置");
        GuiTestSupport.assertTrue(previousOffset > 2, "展开父任务后滚动偏移应足够大，才能覆盖恢复顺序导致的裁剪问题");

        int clickX = widget.getInteractXForTest(targetTask.getId());
        int clickY = widget.getTaskRowCenterYForTest(targetTask.getId());
        int[] listBounds = widget.getBoundsForTest();
        GuiTestSupport.assertTrue(clickY >= listBounds[1] && clickY < listBounds[1] + listBounds[3], "目标任务在点击前应位于当前可视区域内");

        screen.mouseClicked(GuiTestSupport.mouseEvent(clickX, clickY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(clickX, clickY));

        GuiTestSupport.assertEquals(previousOffset, access(screen).getTaskListWidgetForTest().getScrollOffsetForTest(), "展开父任务后点击其他任务应保持原有滚动偏移");
        GuiTestSupport.assertEquals(targetTask.getId(), access(screen).getSelectedTaskForTest().getId(), "展开父任务后点击其他任务仍应正确选中目标任务");
    }

    /**
     * 验证把任务提升为高优先级后，会自动归位到更靠前的优先级分组。
     */
    private static void shouldMovePromotedTaskAheadOfLowerPriorities() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Medium First");
        addTaskViaInput(screen, "High Middle");
        addTaskViaInput(screen, "Low Last");

        Task mediumTask = requireTaskByTitle(screen, "Medium First");
        Task highTask = requireTaskByTitle(screen, "High Middle");
        Task lowTask = requireTaskByTitle(screen, "Low Last");
        mediumTask.setPriority(Task.Priority.MEDIUM);
        highTask.setPriority(Task.Priority.HIGH);
        lowTask.setPriority(Task.Priority.LOW);
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());

        access(screen).selectTaskForTest(lowTask);
        access(screen).openTaskContextMenuForTest(lowTask);
        access(screen).clickContextMenuItemForTest(0);

        GuiTestSupport.assertEquals(
                List.of("High Middle", "Low Last", "Medium First"),
                access(screen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "提升为高优先级后应移动到更靠前的优先级分组"
        );
    }

    /**
     * 验证把任务降为低优先级后，会自动归位到更靠后的优先级分组。
     */
    private static void shouldMoveDemotedTaskBehindHigherPriorities() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "High First");
        addTaskViaInput(screen, "Medium Middle");
        addTaskViaInput(screen, "Low Last");

        Task highTask = requireTaskByTitle(screen, "High First");
        Task mediumTask = requireTaskByTitle(screen, "Medium Middle");
        Task lowTask = requireTaskByTitle(screen, "Low Last");
        highTask.setPriority(Task.Priority.HIGH);
        mediumTask.setPriority(Task.Priority.MEDIUM);
        lowTask.setPriority(Task.Priority.LOW);
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());

        access(screen).selectTaskForTest(highTask);
        access(screen).openTaskContextMenuForTest(highTask);
        access(screen).clickContextMenuItemForTest(2);

        GuiTestSupport.assertEquals(
                List.of("Medium Middle", "Low Last", "High First"),
                access(screen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "降低为低优先级后应移动到更靠后的优先级分组"
        );
    }

    /**
     * 验证优先级归位时会保留同优先级任务之间的手动拖拽顺序。
     */
    private static void shouldKeepManualOrderInsidePriorityBucketAfterPriorityChange() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "High Alpha");
        addTaskViaInput(screen, "High Beta");
        addTaskViaInput(screen, "Gamma");

        Task highAlpha = requireTaskByTitle(screen, "High Alpha");
        Task highBeta = requireTaskByTitle(screen, "High Beta");
        Task gamma = requireTaskByTitle(screen, "Gamma");
        highAlpha.setPriority(Task.Priority.HIGH);
        highBeta.setPriority(Task.Priority.HIGH);
        gamma.setPriority(Task.Priority.MEDIUM);
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());

        dragTaskBefore(screen, highBeta, highAlpha);
        GuiTestSupport.assertEquals(
                List.of("High Beta", "High Alpha", "Gamma"),
                access(screen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "手动拖拽后同优先级任务顺序应先被任务管理器记录"
        );

        access(screen).selectTaskForTest(gamma);
        access(screen).openTaskContextMenuForTest(gamma);
        access(screen).clickContextMenuItemForTest(0);

        GuiTestSupport.assertEquals(
                List.of("High Beta", "High Alpha", "Gamma"),
                access(screen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "优先级归位后应保留原有高优先级任务之间的手动拖拽顺序"
        );
    }

    private static void shouldFilterTasksBySearchAndStatus() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Alpha");
        addTaskViaInput(screen, "Beta");

        ScreenDriver.setText(access(screen).getSearchFieldForTest(), "be");
        GuiTestSupport.assertEquals(1, access(screen).getFilteredTasksForTest().size(), "搜索后应只保留匹配关键字的任务");
        GuiTestSupport.assertEquals("Beta", access(screen).getFilteredTasksForTest().get(0).getTitle(), "搜索后应返回匹配标题的任务");

        ScreenDriver.setText(access(screen).getSearchFieldForTest(), "");
        Task alpha = access(screen).getFilteredTasksForTest().stream()
                .filter(task -> "Alpha".equals(task.getTitle()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("应能找到 Alpha 任务"));
        alpha.setCompleted(true);

        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());

        GuiTestSupport.assertTrue(access(screen).getFilterStatusButtonForTest() == null, "待办界面不应再显示状态筛选按钮");
        GuiTestSupport.assertEquals("active", access(screen).getCurrentFilterForTest(), "当前筛选状态应固定为未完成列表");
        GuiTestSupport.assertEquals(1, access(screen).getFilteredTasksForTest().size(), "未完成列表中只应保留未完成任务");
        GuiTestSupport.assertEquals("Beta", access(screen).getFilteredTasksForTest().get(0).getTitle(), "未完成列表中应只显示 Beta");

        List<String> collapsedRows = access(screen).getTaskListWidgetForTest().getRowDebugSnapshotForTest();
        GuiTestSupport.assertEquals(3, collapsedRows.size(), "默认收起时应包含两个分组标题和一条未完成任务");
        GuiTestSupport.assertTrue(collapsedRows.get(0).startsWith("HEADER:"), "第一行应为未完成分组标题");
        GuiTestSupport.assertEquals("TASK:" + access(screen).getFilteredTasksForTest().get(0).getId(), collapsedRows.get(1), "收起时应仅显示 Beta 任务");
        GuiTestSupport.assertTrue(collapsedRows.get(2).startsWith("HEADER:"), "最后一行应为已完成分组标题");

        access(screen).toggleCompletedSectionForTest();

        List<String> expandedRows = access(screen).getTaskListWidgetForTest().getRowDebugSnapshotForTest();
        GuiTestSupport.assertEquals(4, expandedRows.size(), "展开已完成分组后应额外显示已完成任务");
        GuiTestSupport.assertEquals("TASK:" + alpha.getId(), expandedRows.get(3), "展开已完成分组后应显示 Alpha 任务");
    }

    /**
     * 验证搜索命中子任务时，任务列表会保留父任务并自动展开对应父任务。
     */
    private static void shouldExpandParentWhenSearchMatchesSubtask() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Parent Alpha");
        Task parent = requireTaskByTitle(screen, "Parent Alpha");
        Task child = createSubtask("Child Gear", parent, 0L);
        access(screen).addTaskToManagerForTest(child);
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());

        ScreenDriver.setText(access(screen).getSearchFieldForTest(), "gear");

        List<String> rows = access(screen).getTaskListWidgetForTest().getRowDebugSnapshotForTest();
        GuiTestSupport.assertEquals(1, access(screen).getFilteredTasksForTest().size(), "搜索命中子任务时顶层过滤结果仍应只保留父任务");
        GuiTestSupport.assertEquals(parent.getId(), access(screen).getFilteredTasksForTest().get(0).getId(), "搜索命中子任务时应返回父任务作为上下文");
        GuiTestSupport.assertTrue(rows.contains("TASK:" + parent.getId()), "搜索命中子任务时父任务行应继续可见");
        GuiTestSupport.assertTrue(rows.contains("SUBTASK:" + child.getId()), "搜索命中子任务时应自动展开并显示命中的子任务行");
    }

    /**
     * 验证展开父任务后可直接选中子任务，并把详情区切换到子任务内容。
     */
    private static void shouldSelectSubtaskFromExpandedParentRows() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Parent Beta");
        Task parent = requireTaskByTitle(screen, "Parent Beta");
        Task child = createSubtask("Child Panel", parent, 0L);
        access(screen).addTaskToManagerForTest(child);
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());

        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        screen.mouseClicked(GuiTestSupport.mouseEvent(widget.getExpandToggleCenterXForTest(parent.getId()), widget.getTaskRowCenterYForTest(parent.getId())), false);
        int childRowCenterY = widget.getTaskRowCenterYForTest(child.getId());
        int childInteractX = widget.getInteractXForTest(child.getId());
        screen.mouseClicked(GuiTestSupport.mouseEvent(childInteractX, childRowCenterY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(childInteractX, childRowCenterY));

        GuiTestSupport.assertEquals(child.getId(), access(screen).getSelectedTaskForTest().getId(), "点击子任务行后应切换为子任务选中态");
        GuiTestSupport.assertEquals("Child Panel", access(screen).getTitleFieldForTest().getValue(), "选中子任务后详情标题应切换为子任务标题");
        String parentContextText = access(screen).getSelectedTaskParentContextTextForTest();
        int[] descBounds = access(screen).getDescFieldBoundsForTest();
        GuiTestSupport.assertTrue(!parentContextText.isEmpty(), "选中子任务后详情区应显示所属父任务上下文");
        GuiTestSupport.assertTrue(minecraft.font.width(parentContextText) <= descBounds[2], "选中子任务后所属父任务上下文应限制在详情区可用宽度内");
    }

    /**
     * 验证子任务所属主任务名称过长时，详情区会按可用宽度裁剪文本，避免超出屏幕。
     */
    private static void shouldTrimLongParentTaskContextWithinDetailPanel() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 220, 180);
        String parentTitle = "这是一个非常非常非常非常非常非常长的父任务标题用于验证详情区所属主任务文案会自动裁剪";
        addTaskViaInput(screen, parentTitle);
        Task parent = requireTaskByTitle(screen, parentTitle);
        Task child = createSubtask("Child Overflow", parent, 0L);
        access(screen).addTaskToManagerForTest(child);
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());
        access(screen).selectTaskForTest(child);

        String displayedText = access(screen).getSelectedTaskParentContextTextForTest();
        String fullText = Component.translatable("gui.todolist.label.parent_task", parentTitle).getString();
        int[] descBounds = access(screen).getDescFieldBoundsForTest();

        GuiTestSupport.assertTrue(minecraft.font.width(fullText) > descBounds[2], "前置条件应成立：完整所属主任务文本宽度必须超过详情区可用宽度");
        GuiTestSupport.assertTrue(!displayedText.isEmpty(), "父任务上下文文本不应为空");
        GuiTestSupport.assertTrue(minecraft.font.width(displayedText) <= descBounds[2], "父任务上下文文本应被裁剪到详情区可用宽度内");
        GuiTestSupport.assertTrue(!displayedText.equals(fullText), "父任务上下文文本过长时应显示裁剪后的内容");
    }

    /**
     * 验证父任务详情区的“添加子任务”入口会创建并选中新子任务，并切入标题编辑。
     */
    private static void shouldCreateSubtaskFromParentDetailAction() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Parent Gamma");
        Task parent = requireTaskByTitle(screen, "Parent Gamma");
        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        int clickX = widget.getInteractXForTest(parent.getId());
        int clickY = widget.getTaskRowCenterYForTest(parent.getId());
        screen.mouseClicked(GuiTestSupport.mouseEvent(clickX, clickY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(clickX, clickY));

        GuiTestSupport.assertTrue(access(screen).isAddSubtaskButtonVisibleForTest(), "选中父任务后详情区应显示添加子任务入口");
        int[] addSubtaskButtonBounds = access(screen).getAddSubtaskButtonBoundsForTest();
        int buttonCenterX = addSubtaskButtonBounds[0] + addSubtaskButtonBounds[2] / 2;
        int buttonCenterY = addSubtaskButtonBounds[1] + addSubtaskButtonBounds[3] / 2;
        screen.mouseClicked(GuiTestSupport.mouseEvent(buttonCenterX, buttonCenterY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(buttonCenterX, buttonCenterY));

        Task selected = access(screen).getSelectedTaskForTest();
        GuiTestSupport.assertTrue(selected != null && selected.isSubtask(), "点击添加子任务后应选中新建的子任务");
        GuiTestSupport.assertEquals(parent.getId(), selected.getParentTaskId(), "新子任务应挂载到当前父任务下");
        GuiTestSupport.assertEquals(parent.getProjectId(), selected.getProjectId(), "新子任务应继承父任务项目");
        GuiTestSupport.assertEquals(parent.getScope(), selected.getScope(), "新子任务应继承父任务作用域");
        GuiTestSupport.assertTrue(access(screen).isDetailTitleEditableForTest(), "创建子任务后应自动进入标题编辑状态");
        GuiTestSupport.assertEquals("", access(screen).getTitleFieldForTest().getValue(), "新子任务标题应初始化为空，等待用户输入");

        boolean containsCreatedSubtask = false;
        for (String row : access(screen).getTaskListWidgetForTest().getRowDebugSnapshotForTest()) {
            if (row.equals("SUBTASK:" + selected.getId())) {
                containsCreatedSubtask = true;
                break;
            }
        }
        GuiTestSupport.assertTrue(containsCreatedSubtask, "新建子任务后父任务应自动展开并显示子任务行");
        GuiTestSupport.assertEquals(2, access(screen).getManagedTasksForTest().size(), "创建子任务后当前任务管理器中应新增一条任务");
    }

    /**
     * 验证开启自动保存时，刚创建且仍在编辑中的空白子任务不会被立即清理，
     * 但也不会被自动保存提前落盘。
     */
    private static void shouldKeepNewEmptySubtaskWhileAutoSaveRuns() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        ModConfig.getInstance().setAutoSave(true);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Parent Auto Save Child");
        Task parent = requireTaskByTitle(screen, "Parent Auto Save Child");
        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        int clickX = widget.getInteractXForTest(parent.getId());
        int clickY = widget.getTaskRowCenterYForTest(parent.getId());
        screen.mouseClicked(GuiTestSupport.mouseEvent(clickX, clickY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(clickX, clickY));

        int[] addSubtaskButtonBounds = access(screen).getAddSubtaskButtonBoundsForTest();
        int buttonCenterX = addSubtaskButtonBounds[0] + addSubtaskButtonBounds[2] / 2;
        int buttonCenterY = addSubtaskButtonBounds[1] + addSubtaskButtonBounds[3] / 2;
        screen.mouseClicked(GuiTestSupport.mouseEvent(buttonCenterX, buttonCenterY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(buttonCenterX, buttonCenterY));
        waitForTaskSaveToFinish(screen);

        Task selected = access(screen).getSelectedTaskForTest();
        GuiTestSupport.assertTrue(selected != null && selected.isSubtask(), "自动保存后仍应保留刚创建的空白子任务供继续编辑");
        GuiTestSupport.assertEquals(parent.getId(), selected.getParentTaskId(), "自动保存后子任务仍应挂在原父任务下");
        GuiTestSupport.assertTrue(access(screen).isDetailTitleEditableForTest(), "自动保存后仍应保持标题编辑状态");
        GuiTestSupport.assertEquals(2, access(screen).getManagedTasksForTest().size(), "自动保存期间不应提前删除空白子任务占位项");
        GuiTestSupport.assertTrue(access(screen).hasUnsavedChangesForTest(), "空白子任务占位项不应被自动保存提前清掉未保存状态");
    }

    /**
     * 验证空白子任务在详情区失焦后会被直接丢弃。
     */
    private static void shouldDiscardEmptySubtaskWhenDetailLosesFocus() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        Task parent = createEmptySubtaskViaDetailButton(screen, "Parent Blur Empty Child");

        int[] detailBounds = access(screen).getDetailPanelBoundsForTest();
        int[] titleBounds = access(screen).getDetailTitleFieldBoundsForTest();
        int[] descBounds = access(screen).getDescFieldBoundsForTest();
        int blankX = detailBounds[0] + 10;
        int blankY = Math.min(detailBounds[1] + detailBounds[3] - 10, titleBounds[1] + titleBounds[3] + 4);
        if (blankY >= descBounds[1]) {
            blankY = descBounds[1] - 4;
        }

        screen.mouseClicked(GuiTestSupport.mouseEvent(blankX, blankY), false);

        assertOnlyParentTaskRemains(screen, parent, "详情区失焦后应直接丢弃空白子任务");
        GuiTestSupport.assertEquals(parent.getId(), access(screen).getSelectedTaskForTest().getId(), "失焦后详情区应回退到父任务");
    }

    /**
     * 验证点击父任务切换选中时，会先丢弃当前空白子任务。
     */
    private static void shouldDiscardEmptySubtaskWhenSelectingParentTask() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 420, 250);
        Task parent = createEmptySubtaskViaDetailButton(screen, "Parent Select Self Empty Child");

        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        int parentClickX = widget.getInteractXForTest(parent.getId());
        int parentClickY = widget.getTaskRowCenterYForTest(parent.getId());
        screen.mouseClicked(GuiTestSupport.mouseEvent(parentClickX, parentClickY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(parentClickX, parentClickY));

        assertOnlyParentTaskRemains(screen, parent, "点击父任务后应先清理当前空白子任务");
        GuiTestSupport.assertEquals(parent.getId(), access(screen).getSelectedTaskForTest().getId(), "点击父任务后应选中父任务");
    }

    /**
     * 验证点击其他任务切换选中时，会先丢弃当前空白子任务。
     */
    private static void shouldDiscardEmptySubtaskWhenSelectingAnotherTask() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 420, 250);
        addTaskViaInput(screen, "Sibling Select Other");
        Task sibling = requireTaskByTitle(screen, "Sibling Select Other");
        Task parent = createEmptySubtaskViaDetailButton(screen, "Parent Select Other Empty Child");

        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        int siblingClickX = widget.getInteractXForTest(sibling.getId());
        int siblingClickY = widget.getTaskRowCenterYForTest(sibling.getId());
        screen.mouseClicked(GuiTestSupport.mouseEvent(siblingClickX, siblingClickY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(siblingClickX, siblingClickY));

        GuiTestSupport.assertEquals(2, access(screen).getManagedTasksForTest().size(), "点击其他任务后应只保留父任务和目标任务");
        GuiTestSupport.assertTrue(
                access(screen).getManagedTasksForTest().stream().noneMatch(task -> task.isSubtask() && parent.getId().equals(task.getParentTaskId())),
                "点击其他任务后空白子任务应被移除"
        );
        GuiTestSupport.assertEquals(sibling.getId(), access(screen).getSelectedTaskForTest().getId(), "点击其他任务后应选中目标任务");
    }

    /**
     * 验证空白子任务在按 Esc 关闭界面时会被丢弃，不会残留到已保存数据。
     */
    private static void shouldDiscardEmptySubtaskWhenPressingEscape() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Screen parentScreen = ScreenDriver.createParentScreen("parent");
        TodoScreen screen = new TodoScreen(parentScreen);

        ScreenDriver.init(minecraft, screen);
        Task parent = createEmptySubtaskViaDetailButton(screen, "Parent Escape Empty Child");

        screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 41, 0, false));

        GuiTestSupport.assertEquals(parentScreen, minecraft.getLastScreen(), "按 Esc 后应关闭当前待办界面");
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());
        assertOnlyParentTaskRemains(screen, parent, "按 Esc 退出后不应保留空白子任务");
    }

    /**
     * 验证自动保存窗口结束后，按 Esc 仍会清理空白子任务。
     */
    private static void shouldDiscardAutoSavedEmptySubtaskWhenPressingEscape() {
        GuiTestSupport.resetState();
        ModConfig.getInstance().setAutoSave(true);
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Screen parentScreen = ScreenDriver.createParentScreen("parent");
        TodoScreen screen = new TodoScreen(parentScreen);

        ScreenDriver.init(minecraft, screen);
        Task parent = createEmptySubtaskViaDetailButton(screen, "Parent Escape Persisted Empty Child");
        waitForTaskSaveToFinish(screen);

        screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 41, 0, false));

        GuiTestSupport.assertEquals(parentScreen, minecraft.getLastScreen(), "自动保存窗口结束后按 Esc 也应关闭当前待办界面");
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());
        assertOnlyParentTaskRemains(screen, parent, "自动保存窗口结束后按 Esc 不应保留空白子任务");
    }

    /**
     * 验证通过详情区新增但未输入标题的空子任务不会被保存下来。
     */
    private static void shouldDiscardEmptySubtaskBeforeSaving() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        Task parent = createEmptySubtaskViaDetailButton(screen, "Parent Empty Child");

        access(screen).saveTasksForTest();
        waitForTaskSaveToFinish(screen);
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());

        assertOnlyParentTaskRemains(screen, parent, "空标题子任务在保存后不应继续保留");
    }

    /**
     * 验证自动保存窗口结束后，真实点击底部保存按钮仍会清理空白子任务。
     */
    private static void shouldDiscardAutoSavedEmptySubtaskWhenClickingSaveButton() {
        GuiTestSupport.resetState();
        ModConfig.getInstance().setAutoSave(true);
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Screen parentScreen = ScreenDriver.createParentScreen("parent");
        TodoScreen screen = new TodoScreen(parentScreen);

        ScreenDriver.init(minecraft, screen);
        Task parent = createEmptySubtaskViaDetailButton(screen, "Parent Save Persisted Empty Child");
        waitForTaskSaveToFinish(screen);

        int[] saveBounds = access(screen).getSaveButtonBoundsForTest();
        int saveCenterX = saveBounds[0] + saveBounds[2] / 2;
        int saveCenterY = saveBounds[1] + saveBounds[3] / 2;
        screen.mouseClicked(GuiTestSupport.mouseEvent(saveCenterX, saveCenterY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(saveCenterX, saveCenterY));
        waitForTaskSaveToFinish(screen);

        GuiTestSupport.assertEquals(parentScreen, minecraft.getLastScreen(), "点击底部保存按钮后应关闭当前待办界面");
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());
        assertOnlyParentTaskRemains(screen, parent, "自动保存窗口结束后点击保存不应保留空白子任务");
    }

    /**
     * 验证执行取消关闭语义时，空白子任务不会继续保留。
     */
    private static void shouldDiscardEmptySubtaskWhenClickingCancel() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Screen parentScreen = ScreenDriver.createParentScreen("parent");
        TodoScreen screen = new TodoScreen(parentScreen);

        ScreenDriver.init(minecraft, screen);
        Task parent = createEmptySubtaskViaDetailButton(screen, "Parent Cancel Empty Child");

        screen.onClose();

        GuiTestSupport.assertEquals(parentScreen, minecraft.getLastScreen(), "点击取消后应关闭当前待办界面");
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());
        assertOnlyParentTaskRemains(screen, parent, "点击取消后不应保留空白子任务");
    }

    /**
     * 验证底部取消按钮真实点击时，也会执行取消关闭语义并丢弃空白子任务。
     */
    private static void shouldDiscardEmptySubtaskWhenClickingCancelButton() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Screen parentScreen = ScreenDriver.createParentScreen("parent");
        TodoScreen screen = new TodoScreen(parentScreen);

        ScreenDriver.init(minecraft, screen);
        Task parent = createEmptySubtaskViaDetailButton(screen, "Parent Cancel Button Empty Child");

        int[] cancelBounds = access(screen).getCancelButtonBoundsForTest();
        int cancelCenterX = cancelBounds[0] + cancelBounds[2] / 2;
        int cancelCenterY = cancelBounds[1] + cancelBounds[3] / 2;
        screen.mouseClicked(GuiTestSupport.mouseEvent(cancelCenterX, cancelCenterY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(cancelCenterX, cancelCenterY));

        GuiTestSupport.assertEquals(parentScreen, minecraft.getLastScreen(), "点击底部取消按钮后应关闭当前待办界面");
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());
        assertOnlyParentTaskRemains(screen, parent, "点击底部取消按钮后不应保留空白子任务");
    }

    /**
     * 验证自动保存窗口结束后，真实点击底部取消按钮仍会清理空白子任务。
     */
    private static void shouldDiscardAutoSavedEmptySubtaskWhenClickingCancelButton() {
        GuiTestSupport.resetState();
        ModConfig.getInstance().setAutoSave(true);
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Screen parentScreen = ScreenDriver.createParentScreen("parent");
        TodoScreen screen = new TodoScreen(parentScreen);

        ScreenDriver.init(minecraft, screen);
        Task parent = createEmptySubtaskViaDetailButton(screen, "Parent Cancel Persisted Empty Child");
        waitForTaskSaveToFinish(screen);

        int[] cancelBounds = access(screen).getCancelButtonBoundsForTest();
        int cancelCenterX = cancelBounds[0] + cancelBounds[2] / 2;
        int cancelCenterY = cancelBounds[1] + cancelBounds[3] / 2;
        screen.mouseClicked(GuiTestSupport.mouseEvent(cancelCenterX, cancelCenterY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(cancelCenterX, cancelCenterY));

        GuiTestSupport.assertEquals(parentScreen, minecraft.getLastScreen(), "点击底部取消按钮后应关闭当前待办界面");
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());
        assertOnlyParentTaskRemains(screen, parent, "自动保存窗口结束后点击取消不应保留空白子任务");
    }

    /**
     * 验证 H2 后端下已完成分组收起时只显示总数，展开后再加载具体已完成任务。
     */
    private static void shouldUseH2CompletedCountWhenCompletedSectionCollapsed() {
        GuiTestSupport.resetState();
        H2StorageBootstrap.resetAllForTests();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Active H2 Task");
        addTaskViaInput(screen, "Done H2 Task 1");
        addTaskViaInput(screen, "Done H2 Task 2");
        addTaskViaInput(screen, "Done H2 Task 3");
        List<Task> tasks = access(screen).getCurrentManagerTasksForTest();
        Task active = requireTaskByTitle(screen, "Active H2 Task");
        List<Task> completedTasks = tasks.stream()
                .filter(task -> task.getTitle().startsWith("Done H2 Task"))
                .toList();
        completedTasks.forEach(task -> task.setCompleted(true));
        access(screen).saveTasksForTest();
        waitForTaskSaveToFinish(screen);
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());
        access(screen).clearSelectedTaskForTest();
        if (access(screen).isCompletedSectionExpandedForTest()) {
            access(screen).toggleCompletedSectionForTest();
        }

        List<String> collapsedRows = access(screen).getTaskListWidgetForTest().getRowDebugSnapshotForTest();
        GuiTestSupport.assertEquals(
                List.of(
                        "HEADER:v 未完成（1）",
                        "TASK:" + active.getId(),
                        "HEADER:> 已完成（3）"
                ),
                collapsedRows,
                "H2 已完成分组收起时应只显示两个标题和一条未完成任务"
        );

        access(screen).toggleCompletedSectionForTest();

        List<String> expandedRows = access(screen).getTaskListWidgetForTest().getRowDebugSnapshotForTest();
        GuiTestSupport.assertEquals(6, expandedRows.size(), "H2 已完成分组展开后应显示三个已完成任务");
        for (Task completedTask : completedTasks) {
            GuiTestSupport.assertTrue(expandedRows.contains("TASK:" + completedTask.getId()), "H2 展开后应显示已完成任务 " + completedTask.getTitle());
        }
    }

    /**
     * 验证个人视图下点击已完成任务的复选框后可以恢复为未完成。
     */
    private static void shouldAllowUncompleteCompletedTaskInPersonalView() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Completed Personal Task");
        Task task = access(screen).getCurrentManagerTasksForTest().get(0);
        task.setCompleted(true);
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());
        access(screen).toggleCompletedSectionForTest();

        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        screen.mouseClicked(GuiTestSupport.mouseEvent(widget.getCheckboxCenterXForTest(), widget.getCheckboxCenterYForTest()), false);

        GuiTestSupport.assertFalse(access(screen).getCurrentManagerTasksForTest().get(0).isCompleted(), "个人视图下点击已完成任务的复选框后应恢复为未完成");
        waitForTaskSaveToFinish(screen);
    }

    /**
     * 验证已完成任务取消勾选后，会立即回到未完成分组而不必先保存。
     */
    private static void shouldShowUncompletedTaskInActiveSectionImmediately() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Completed Personal Task");
        Task task = access(screen).getCurrentManagerTasksForTest().get(0);
        task.setCompleted(true);
        access(screen).switchProjectForTest(access(screen).getCurrentProjectForTest());
        access(screen).toggleCompletedSectionForTest();

        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        screen.mouseClicked(GuiTestSupport.mouseEvent(widget.getCheckboxCenterXForTest(), widget.getCheckboxCenterYForTest()), false);

        List<String> rows = access(screen).getTaskListWidgetForTest().getRowDebugSnapshotForTest();
        GuiTestSupport.assertEquals(1, access(screen).getFilteredTasksForTest().size(), "取消已完成后应立即重新进入未完成任务列表");
        GuiTestSupport.assertEquals("TASK:" + task.getId(), rows.get(1), "取消已完成后任务应立即显示在未完成分组中");
        GuiTestSupport.assertEquals(3, rows.size(), "取消已完成后已完成分组应只保留标题行");
        waitForTaskSaveToFinish(screen);
    }

    /**
     * 验证存在选中任务时，只要快速新增输入框聚焦，回车仍可新增任务。
     */
    private static void shouldAllowEnterAddWhileTaskSelected() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Alpha");
        Task task = access(screen).getCurrentManagerTasksForTest().get(0);
        access(screen).selectTaskForTest(task);

        ScreenDriver.setText(access(screen).getQuickAddFieldForTest(), "Beta");
        addTaskViaEnter(screen);

        List<Task> tasks = access(screen).getCurrentManagerTasksForTest();
        GuiTestSupport.assertEquals(2, tasks.size(), "选中任务时在快速新增框按回车仍应新增任务");
        GuiTestSupport.assertEquals("Beta", tasks.get(1).getTitle(), "新增任务标题应来自快速新增输入框");
    }

    /**
     * 验证快速新增、详情标题和标签输入框会显示更明确的提示文案。
     */
    private static void shouldUseClearInputHintsForQuickAddAndDetailFields() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Hint Task");
        Task task = access(screen).getCurrentManagerTasksForTest().get(0);
        access(screen).selectTaskForTest(task);

        GuiTestSupport.assertEquals(
                "gui.todolist.input.quick_add.placeholder",
                access(screen).getQuickAddHintTextForTest(),
                "快速新增输入框应提示可直接输入标题并回车创建"
        );
        GuiTestSupport.assertEquals(
                "gui.todolist.input.title.edit.placeholder",
                access(screen).getTitleHintTextForTest(),
                "详情标题输入框应提示当前用于编辑任务标题"
        );
        GuiTestSupport.assertEquals(
                "gui.todolist.input.description.placeholder",
                access(screen).getDescFieldMessageTextForTest(),
                "描述输入框应显示补充任务说明提示"
        );
        GuiTestSupport.assertEquals(
                "gui.todolist.input.tags.placeholder",
                access(screen).getTagHintTextForTest(),
                "标签输入框应显示标签格式提示"
        );
    }

    private static void shouldSavePersonalTasksAndClearUnsavedState() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Alpha");
        access(screen).saveTasksForTest();
        waitForTaskSaveToFinish(screen);

        GuiTestSupport.assertEquals(1, ops.getReplaceAllTaskCalls().size(), "保存个人任务后应向桥接层发送整表替换");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "保存后应清除未保存状态");
        GuiTestSupport.assertEquals(1, minecraft.getTestPlayerMessages().size(), "保存成功后应给玩家发送一条提示消息");
        GuiTestSupport.assertNotNull(minecraft.getLastScreen(), "保存后应返回父界面");
    }

    /**
     * 验证真实点击底部保存按钮时，也会执行保存并关闭界面。
     */
    private static void shouldSavePersonalTasksWhenClickingSaveButton() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Screen parentScreen = ScreenDriver.createParentScreen("parent");
        TodoScreen screen = new TodoScreen(parentScreen);

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Alpha");

        int[] saveBounds = access(screen).getSaveButtonBoundsForTest();
        int saveCenterX = saveBounds[0] + saveBounds[2] / 2;
        int saveCenterY = saveBounds[1] + saveBounds[3] / 2;
        screen.mouseClicked(GuiTestSupport.mouseEvent(saveCenterX, saveCenterY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(saveCenterX, saveCenterY));
        waitForTaskSaveToFinish(screen);

        GuiTestSupport.assertEquals(1, ops.getReplaceAllTaskCalls().size(), "点击底部保存按钮后应向桥接层发送整表替换");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "点击底部保存按钮后应清除未保存状态");
        GuiTestSupport.assertEquals(1, minecraft.getTestPlayerMessages().size(), "点击底部保存按钮成功后应给玩家发送一条提示消息");
        GuiTestSupport.assertEquals(parentScreen, minecraft.getLastScreen(), "点击底部保存按钮后应返回父界面");
    }

    /**
     * 验证关闭界面时会丢弃未保存的个人任务改动。
     */
    private static void shouldDiscardUnsavedPersonalChangesOnClose() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        ModConfig.getInstance().setAutoSave(false);
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Alpha");
        GuiTestSupport.assertEquals(1, access(screen).getCurrentManagerTasksForTest().size(), "关闭前当前任务管理器中应存在未保存任务");

        screen.onClose();

        GuiTestSupport.assertEquals(0, access(screen).getCurrentManagerTasksForTest().size(), "关闭后未保存的个人任务应被丢弃");
        GuiTestSupport.assertEquals(0, ops.getRequestTeamSyncCallCount(), "关闭个人任务界面时不应请求团队同步");
        GuiTestSupport.assertFalse(TodoScreen.hasPersonalUnsavedChanges(), "关闭后应清除个人未保存标记");
    }

    /**
     * 验证关闭存在未保存改动的团队视图时，会请求团队数据同步。
     */
    private static void shouldRequestTeamSyncWhenClosingUnsavedTeamChanges() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-dev", "Dev Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Team Task");

        screen.onClose();

        GuiTestSupport.assertEquals(1, ops.getRequestTeamSyncCallCount(), "关闭未保存的团队视图时应请求团队同步");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "关闭后应清除团队视图的未保存状态");
    }

    /**
     * 验证团队任务后台保存未完成时关闭界面，不会请求旧数据同步覆盖本地最新操作。
     */
    private static void shouldKeepInFlightTeamSaveWhenClosingScreen() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-close-inflight", "Close Inflight Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        addTaskViaInput(screen, "Close Inflight Team Task");
        Task task = requireTaskByTitle(screen, "Close Inflight Team Task");
        access(screen).selectTaskForTest(task);

        CountDownLatch saveExecutorStarted = new CountDownLatch(1);
        CountDownLatch releaseSaveExecutor = new CountDownLatch(1);
        TodoScreenTestAccess.occupyTaskSaveExecutorForTest(saveExecutorStarted, releaseSaveExecutor);
        awaitLatch(saveExecutorStarted, "后台保存线程应在关闭界面测试前被占用");

        try {
            access(screen).triggerClaimTaskForTest();
            GuiTestSupport.assertTrue(access(screen).isTaskSaveInFlightForTest(), "领取后应存在后台团队保存");

            screen.onClose();

            GuiTestSupport.assertEquals(0, ops.getRequestTeamSyncCallCount(), "关闭时已有后台保存则不应请求团队旧同步");
        } finally {
            releaseSaveExecutor.countDown();
        }
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(1, ops.getReplaceTeamTaskCalls().size(), "后台保存完成后仍应提交团队整表替换");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "后台保存完成后应清理未保存状态");
    }

    /**
     * 验证关闭界面时即使团队保存仍在进行，也会丢弃未保存的个人任务临时改动。
     */
    private static void shouldDiscardPersonalChangesWhenClosingDuringTeamSave() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        TodoScreenTestAccess.resetGuiStateForTest();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        Project personalProject = createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-close-mixed-inflight", "Close Mixed Inflight Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Unsaved Personal During Team Save");
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        addTaskViaInput(screen, "Team Save During Personal Dirty");
        Task task = requireTaskByTitle(screen, "Team Save During Personal Dirty");
        access(screen).selectTaskForTest(task);
        CountDownLatch saveExecutorStarted = new CountDownLatch(1);
        CountDownLatch releaseSaveExecutor = new CountDownLatch(1);
        TodoScreenTestAccess.occupyTaskSaveExecutorForTest(saveExecutorStarted, releaseSaveExecutor);
        awaitLatch(saveExecutorStarted, "后台保存线程应在混合关闭测试前被占用");

        try {
            access(screen).triggerClaimTaskForTest();
            GuiTestSupport.assertTrue(access(screen).isTaskSaveInFlightForTest(), "团队领取后应存在后台保存");

            screen.onClose();

            GuiTestSupport.assertFalse(TodoScreen.hasPersonalUnsavedChanges(), "关闭时应丢弃不在保存中的个人未保存状态");
        } finally {
            releaseSaveExecutor.countDown();
        }
        waitForTaskSaveToFinish(screen);
        TodoScreen reopenedScreen = new TodoScreen(ScreenDriver.createParentScreen("parent"));
        ScreenDriver.init(minecraft, reopenedScreen);
        access(reopenedScreen).switchProjectForTest(personalProject);
        GuiTestSupport.assertEquals(List.of(),
                access(reopenedScreen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "重新打开个人项目时不应看到关闭前未保存的个人任务");
        GuiTestSupport.assertEquals(1, ops.getReplaceTeamTaskCalls().size(), "团队后台保存仍应正常提交");
    }

    /**
     * 验证关闭脏团队界面时，会丢弃期间暂存的团队同步快照，避免串到下一次会话。
     */
    private static void shouldDropDeferredTeamSyncWhenClosingDirtyTeamScreen() {
        GuiTestSupport.resetState();
        TodoScreenTestAccess.resetGuiStateForTest();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-close-deferred-sync", "Close Deferred Sync Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("sync"));

        ScreenDriver.init(minecraft, screen);
        minecraft.gui.setScreen(screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        addTaskViaInput(screen, "Local Dirty Before Close");
        TodoScreen.applySyncedTeamTasks(minecraft, List.of(createTeamTask("Stale Deferred Team Sync", teamProject.getId(), false)));

        screen.onClose();

        TodoScreen reopenedScreen = new TodoScreen(ScreenDriver.createParentScreen("sync"));
        ScreenDriver.init(minecraft, reopenedScreen);
        minecraft.gui.setScreen(reopenedScreen);
        access(reopenedScreen).switchProjectForTest(teamProject);
        access(reopenedScreen).switchToTeamAllViewForTest();
        addTaskViaInput(reopenedScreen, "Fresh Team Save After Close");
        access(reopenedScreen).saveTasksForTest();
        waitForTaskSaveToFinish(reopenedScreen);

        GuiTestSupport.assertEquals(List.of("Fresh Team Save After Close"),
                access(reopenedScreen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "关闭前暂存的团队同步不应在下一次保存后应用");
    }

    /**
     * 验证未选中项目时新增任务，会显示提示且不会实际创建任务。
     */
    private static void shouldShowNotificationWhenAddingWithoutProject() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(null);
        ScreenDriver.setText(access(screen).getTitleFieldForTest(), "Orphan Task");
        addTaskViaEnter(screen);

        GuiTestSupport.assertEquals(1, access(screen).getNotificationCountForTest(), "未选择项目时新增任务应显示提示");
        GuiTestSupport.assertEquals(0, access(screen).getCurrentManagerTasksForTest().size(), "未选择项目时不应真正新增任务");
    }

    /**
     * 验证通过上下文菜单修改优先级后，会更新任务、关闭菜单并标记未保存。
     */
    private static void shouldOpenContextMenuAndApplyPriorityAction() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Alpha");
        Task task = access(screen).getFilteredTasksForTest().get(0);

        access(screen).selectTaskForTest(task);
        access(screen).openTaskContextMenuForTest(task);
        GuiTestSupport.assertTrue(access(screen).hasContextMenuForTest(), "打开上下文菜单后应处于菜单打开状态");
        GuiTestSupport.assertEquals(6, access(screen).getContextMenuItemTextsForTest().size(), "父任务上下文菜单应包含优先级、触发器、添加子任务和删除操作");

        access(screen).clickContextMenuItemForTest(0);

        GuiTestSupport.assertEquals(Task.Priority.HIGH, task.getPriority(), "通过上下文菜单修改后任务优先级应更新");
        GuiTestSupport.assertEquals(1, ops.getUpdateTaskCalls().size(), "通过上下文菜单修改优先级后应发送更新请求");
        GuiTestSupport.assertFalse(access(screen).hasContextMenuForTest(), "执行上下文菜单操作后应关闭菜单");
        GuiTestSupport.assertTrue(access(screen).hasUnsavedChangesForTest(), "通过上下文菜单修改任务后应标记未保存状态");
    }

    /**
     * 验证父任务上下文菜单中的“添加子任务”会创建并选中新子任务。
     */
    private static void shouldCreateSubtaskFromParentContextMenuAction() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Parent Delta");
        Task parent = access(screen).getFilteredTasksForTest().get(0);

        access(screen).selectTaskForTest(parent);
        access(screen).openTaskContextMenuForTest(parent);
        GuiTestSupport.assertEquals(6, access(screen).getContextMenuItemTextsForTest().size(), "父任务上下文菜单应包含添加子任务入口");

        access(screen).clickContextMenuItemForTest(4);

        Task selected = access(screen).getSelectedTaskForTest();
        GuiTestSupport.assertTrue(selected != null && selected.isSubtask(), "通过上下文菜单添加后应选中新建子任务");
        GuiTestSupport.assertEquals(parent.getId(), selected.getParentTaskId(), "右键新增的子任务应挂到当前父任务下");
        GuiTestSupport.assertTrue(access(screen).isDetailTitleEditableForTest(), "通过上下文菜单创建子任务后应进入标题编辑");
        GuiTestSupport.assertFalse(access(screen).hasContextMenuForTest(), "执行上下文菜单操作后应关闭菜单");
    }

    /**
     * 验证带触发器的任务可从右键菜单直接清除触发器并保存。
     */
    private static void shouldClearTriggerFromContextMenu() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Trigger Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        task.setTrigger(new TaskTrigger(TaskTrigger.Type.ITEM_COLLECT, "minecraft:iron_ingot", 32));

        access(screen).selectTaskForTest(task);
        access(screen).openTaskContextMenuForTest(task);
        GuiTestSupport.assertEquals(7, access(screen).getContextMenuItemTextsForTest().size(),
                "带触发器任务的右键菜单应包含触发器编辑与清除入口");

        access(screen).clickContextMenuItemForTest(4);

        GuiTestSupport.assertFalse(task.hasTrigger(), "点击清除触发器后任务不应再保留触发器");
        GuiTestSupport.assertTrue(access(screen).hasUnsavedChangesForTest(), "清除触发器后应标记未保存状态");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertTrue(ops.getReplaceAllTaskCalls().size() + ops.getUpdateTaskCalls().size() >= 1,
                "清除触发器后应向桥接层提交保存请求");
    }

    /**
     * 验证在分配玩家弹窗中搜索并选择成员后，会更新任务分配并返回主界面。
     */
    private static void shouldSearchAndAssignPlayerFromAssignScreen() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-dev", "Dev Team");
        teamProject.addMember(ALICE_ID.toString(), Project.ProjectRole.MEMBER, "alice");
        teamProject.addMember(BOB_ID.toString(), Project.ProjectRole.MEMBER, "bob");
        installOnlinePlayers(minecraft,
                createPlayerInfo(OWNER_ID, "owner"),
                createPlayerInfo(ALICE_ID, "alice"),
                createPlayerInfo(BOB_ID, "bob"),
                createPlayerInfo(CHARLIE_ID, "charlie"));
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Team Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);

        Screen assignScreen = access(screen).createAssignPlayerScreenForTest(task);
        ScreenDriver.init(minecraft, assignScreen);
        GuiTestSupport.assertEquals(List.of("owner", "alice", "bob"), access(screen).getAssignablePlayerNamesForTest(assignScreen), "指派列表应只展示团队项目成员且 owner 只出现一次");
        access(screen).setAssignPlayerSearchForTest(assignScreen, "bo");
        GuiTestSupport.assertEquals(List.of("bob"), access(screen).getAssignablePlayerNamesForTest(assignScreen), "搜索分配玩家时应只保留匹配结果");

        int syncCallsBeforeAssign = ops.getReplaceTeamTaskCalls().size();
        access(screen).clickAssignPlayerRowForTest(assignScreen, 0);

        GuiTestSupport.assertEquals("bob", task.getAssigneeName(), "点击玩家后应把任务分配给对应成员");
        GuiTestSupport.assertEquals("20000000-0000-0000-0000-000000000003", task.getAssigneeUuid(), "分配后应写入对应玩家 UUID");
        GuiTestSupport.assertEquals(1, access(screen).getNotificationCountForTest(), "分配任务后应显示成功提示");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeAssign + 1, ops.getReplaceTeamTaskCalls().size(), "分配任务后应立即同步团队任务整表");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "分配任务后不应残留未保存状态");
        GuiTestSupport.assertEquals(screen, minecraft.getLastScreen(), "完成分配后应返回主界面");
    }

    /**
     * 校验“指派他人”弹窗会保留离线项目成员，并允许直接将任务指派给该离线成员。
     */
    private static void shouldListOfflineProjectMembersInAssignScreen() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-offline-member", "Offline Member Team");
        teamProject.addMember(ALICE_ID.toString(), Project.ProjectRole.MEMBER, "alice");
        teamProject.addMember(BOB_ID.toString(), Project.ProjectRole.MEMBER, "bob");
        installOnlinePlayers(minecraft,
                createPlayerInfo(OWNER_ID, "owner"),
                createPlayerInfo(ALICE_ID, "alice"),
                createPlayerInfo(CHARLIE_ID, "charlie"));
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Offline Assign Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);

        Screen assignScreen = access(screen).createAssignPlayerScreenForTest(task);
        ScreenDriver.init(minecraft, assignScreen);

        GuiTestSupport.assertEquals(List.of("owner", "alice", "bob"), access(screen).getAssignablePlayerNamesForTest(assignScreen), "离线项目成员也应出现在指派列表中，在线非成员不应出现");
        access(screen).setAssignPlayerSearchForTest(assignScreen, "bo");
        GuiTestSupport.assertEquals(List.of("bob"), access(screen).getAssignablePlayerNamesForTest(assignScreen), "搜索离线项目成员时也应命中缓存名称");

        int syncCallsBeforeAssign = ops.getReplaceTeamTaskCalls().size();
        access(screen).clickAssignPlayerRowForTest(assignScreen, 0);

        GuiTestSupport.assertEquals("bob", task.getAssigneeName(), "离线成员被选中后应写入缓存名称");
        GuiTestSupport.assertEquals(BOB_ID.toString(), task.getAssigneeUuid(), "离线成员被选中后应写入对应 UUID");
        waitForTaskSaveToFinish(screen);
        GuiTestSupport.assertEquals(syncCallsBeforeAssign + 1, ops.getReplaceTeamTaskCalls().size(), "指派离线成员后应立即同步团队任务整表");
        GuiTestSupport.assertFalse(access(screen).hasUnsavedChangesForTest(), "指派离线成员后不应残留未保存状态");
        GuiTestSupport.assertEquals(screen, minecraft.getLastScreen(), "指派离线成员后应返回主界面");
    }

    /**
     * 验证“指派他人”弹窗在候选成员过多时会启用滚动列表，并将滚动偏移限制在最后一屏范围内。
     */
    private static void shouldClampAssignDialogScrollOffsetWhenMembersOverflow() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-assign-overflow", "Assign Overflow Team");
        teamProject.addMember(ALICE_ID.toString(), Project.ProjectRole.MEMBER, "alice");
        teamProject.addMember(BOB_ID.toString(), Project.ProjectRole.MEMBER, "bob");
        teamProject.addMember(CHARLIE_ID.toString(), Project.ProjectRole.MEMBER, "charlie");
        teamProject.addMember(DAVID_ID.toString(), Project.ProjectRole.MEMBER, "david");
        teamProject.addMember(ERIN_ID.toString(), Project.ProjectRole.MEMBER, "erin");
        teamProject.addMember(FRANK_ID.toString(), Project.ProjectRole.MEMBER, "frank");
        teamProject.addMember(GRACE_ID.toString(), Project.ProjectRole.MEMBER, "grace");
        teamProject.addMember(HEIDI_ID.toString(), Project.ProjectRole.MEMBER, "heidi");
        installOnlinePlayers(minecraft, createPlayerInfo(OWNER_ID, "owner"));
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Assign Overflow Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);

        Screen assignScreen = access(screen).createAssignPlayerScreenForTest(task);
        ScreenDriver.init(minecraft, assignScreen);

        int candidateCount = access(screen).getAssignablePlayerNamesForTest(assignScreen).size();
        int visibleRows = access(screen).getAssignPlayerVisibleRowsForTest(assignScreen);
        GuiTestSupport.assertTrue(candidateCount > visibleRows, "候选成员超出可见行数时才能验证滚动列表");

        access(screen).scrollAssignPlayerListForTest(assignScreen, candidateCount + 2);

        int expectedMaxOffset = candidateCount - visibleRows;
        GuiTestSupport.assertEquals(expectedMaxOffset, access(screen).getAssignPlayerScrollOffsetForTest(assignScreen), "指派列表滚动时应停在最后一屏，不应越过可见范围");
    }

    /**
     * 验证小窗口下“指派他人”弹窗会压缩成员列表高度，确保底部取消按钮仍位于界面内部。
     */
    private static void shouldKeepAssignDialogCancelButtonInsideSmallScreen() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-small-screen", "Small Screen Team");
        teamProject.addMember(ALICE_ID.toString(), Project.ProjectRole.MEMBER, "alice");
        installOnlinePlayers(minecraft,
                createPlayerInfo(OWNER_ID, "owner"),
                createPlayerInfo(ALICE_ID, "alice"));
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Small Screen Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);

        Screen assignScreen = access(screen).createAssignPlayerScreenForTest(task);
        GuiTestSupport.initScreen(minecraft, assignScreen, 320, 170);

        List<Button> buttons = ScreenDriver.getButtons(assignScreen);
        GuiTestSupport.assertTrue(!buttons.isEmpty(), "指派弹窗初始化后应创建按钮");
        Button cancelButton = buttons.get(buttons.size() - 1);
        GuiTestSupport.assertTrue(cancelButton.getY() + cancelButton.getHeight() <= 170, "小窗口下取消按钮不应被挤出界面底部");
    }

    /**
     * 创建默认个人项目并加入项目管理器。
     *
     * @return 默认个人项目
     */
    private static Project createDefaultPersonalProject() {
        Project project = new Project(ProjectNameFormatter.DEFAULT_PERSONAL_PROJECT_KEY, Project.Scope.PERSONAL, OWNER_ID.toString());
        project.setId(ProjectNameFormatter.DEFAULT_PERSONAL_PROJECT_ID);
        TodoListCommon.getProjectManager().addProject(project);
        return project;
    }

    /**
     * 创建默认团队项目并加入项目管理器。
     *
     * @return 默认团队项目
     */
    private static Project createDefaultTeamProject() {
        Project project = new Project(ProjectNameFormatter.DEFAULT_TEAM_PROJECT_KEY, Project.Scope.TEAM, OWNER_ID.toString());
        project.setId(ProjectNameFormatter.DEFAULT_TEAM_PROJECT_ID);
        TodoListCommon.getProjectManager().addProject(project);
        return project;
    }

    /**
     * 创建一个团队项目并加入项目管理器。
     *
     * @param id 项目 ID
     * @param name 项目名称
     * @return 创建后的团队项目
     */
    private static Project createTeamProject(String id, String name) {
        Project project = new Project(name, Project.Scope.TEAM, OWNER_ID.toString());
        project.setId(id);
        TodoListCommon.getProjectManager().addProject(project);
        return project;
    }

    /**
     * 创建一个额外的个人项目，供项目侧栏测试使用。
     *
     * @param id 项目标识
     * @param name 项目名称
     * @return 创建后的个人项目
     */
    private static Project createPersonalProject(String id, String name) {
        Project project = new Project(name, Project.Scope.PERSONAL, OWNER_ID.toString());
        project.setId(id);
        TodoListCommon.getProjectManager().addProject(project);
        return project;
    }

    /**
     * 创建一条个人任务测试数据。
     *
     * @param title 任务标题
     * @param projectId 所属个人项目 ID
     * @param completed 是否已完成
     * @return 个人任务
     */
    private static Task createPersonalTask(String title, String projectId, boolean completed) {
        Task task = new Task(title, "");
        task.setScope(Task.Scope.PERSONAL);
        task.setProjectId(projectId);
        task.setCompleted(completed);
        return task;
    }

    /**
     * 创建一条团队任务测试数据。
     *
     * @param title 任务标题
     * @param projectId 所属团队项目 ID
     * @param completed 是否已完成
     * @return 团队任务
     */
    private static Task createTeamTask(String title, String projectId, boolean completed) {
        Task task = new Task(title, "");
        task.setScope(Task.Scope.TEAM);
        task.setProjectId(projectId);
        task.setCompleted(completed);
        return task;
    }

    /**
     * 等待待办界面的后台任务保存完成，供异步持久化断言使用。
     *
     * @param screen 待办界面
     */
    private static void waitForTaskSaveToFinish(TodoScreen screen) {
        long deadline = System.currentTimeMillis() + 5_000L;
        while (access(screen).isTaskSaveInFlightForTest() && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(10L);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("等待后台任务保存时被中断", exception);
            }
        }
        GuiTestSupport.assertFalse(access(screen).isTaskSaveInFlightForTest(), "后台任务保存应在超时前完成");
    }

    /**
     * 等待测试同步信号到达，避免异步保存用例依赖线程调度时序。
     *
     * @param latch 等待的同步信号
     * @param failureMessage 超时或中断时的失败提示
     */
    private static void awaitLatch(CountDownLatch latch, String failureMessage) {
        try {
            if (!latch.await(1, TimeUnit.SECONDS)) {
                throw new AssertionError(failureMessage);
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(failureMessage, exception);
        }
    }

    /**
     * 创建一个由外部玩家拥有的团队项目，默认不包含当前测试玩家成员身份。
     *
     * @param id 项目标识
     * @param name 项目名称
     * @return 创建后的团队项目
     */
    private static Project createExternalTeamProject(String id, String name) {
        Project project = new Project(name, Project.Scope.TEAM, EXTERNAL_OWNER_ID.toString());
        project.setId(id);
        TodoListCommon.getProjectManager().addProject(project);
        return project;
    }

    /**
     * 通过标题输入框新增一条任务。
     *
     * @param screen 待操作界面
     * @param title 任务标题
     */
    private static void addTaskViaInput(TodoScreen screen, String title) {
        ScreenDriver.setText(access(screen).getQuickAddFieldForTest(), title);
        addTaskViaEnter(screen);
    }

    /**
     * 通过回车键触发新增任务流程。
     *
     * @param screen 待操作界面
     */
    private static void addTaskViaEnter(TodoScreen screen) {
        access(screen).getQuickAddFieldForTest().setFocused(true);
        ScreenDriver.pressEnter(screen);
    }

    /**
     * 断言矩形区域完全位于给定屏幕范围内。
     *
     * @param bounds 待校验的矩形边界
     * @param screenWidth 屏幕宽度
     * @param screenHeight 屏幕高度
     * @param message 断言失败提示
     */
    /**
     * 聚焦项目搜索输入框，触发前缀下拉提示显示。
     *
     * @param screen 目标界面
     */
    private static void focusProjectSearchField(TodoScreen screen) {
        access(screen).focusProjectSearchFieldForTest();
    }

    /**
     * 点击指定的项目搜索前缀候选项。
     *
     * @param screen 目标界面
     * @param index 候选项索引
     */
    private static void clickProjectSearchPrefixSuggestion(TodoScreen screen, int index) {
        int[] bounds = access(screen).getProjectSearchPrefixSuggestionBoundsForTest(index);
        int x = bounds[0] + Math.max(1, bounds[2] / 2);
        int y = bounds[1] + Math.max(1, bounds[3] / 2);
        screen.mouseClicked(GuiTestSupport.mouseEvent(x, y), false);
    }

    /**
     * 按标题查找当前界面中的任务，找不到时直接抛出断言。
     *
     * @param screen 目标界面
     * @param title 任务标题
     * @return 匹配到的任务
     */
    private static Task requireTaskByTitle(TodoScreen screen, String title) {
        return access(screen).getCurrentManagerTasksForTest().stream()
                .filter(task -> title.equals(task.getTitle()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("应能找到任务: " + title));
    }

    /**
     * 基于父任务构造一条测试子任务，继承项目与作用域上下文。
     *
     * @param title 子任务标题
     * @param parent 父任务
     * @param subtaskSortOrder 父内顺序
     * @return 测试子任务
     */
    private static Task createSubtask(String title, Task parent, long subtaskSortOrder) {
        Task task = new Task(title, "");
        task.setProjectId(parent == null ? null : parent.getProjectId());
        task.setScope(parent == null ? Task.Scope.PERSONAL : parent.getScope());
        task.setCreatorUuid(parent == null ? null : parent.getCreatorUuid());
        task.setAssigneeUuid(parent == null ? null : parent.getAssigneeUuid());
        task.setAssigneeName(parent == null ? null : parent.getAssigneeName());
        task.setParentTaskId(parent == null ? null : parent.getId());
        task.setSubtaskSortOrder(subtaskSortOrder);
        return task;
    }

    /**
     * 将源任务拖拽到目标任务之前，用于校验任务列表的手动排序逻辑。
     *
     * @param screen 目标界面
     * @param sourceTask 需要移动的任务
     * @param targetTask 目标位置前方的任务
     */
    private static void dragTaskBefore(TodoScreen screen, Task sourceTask, Task targetTask) {
        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        widget.ensureVisible(sourceTask);
        widget.ensureVisible(targetTask);
        int interactX = widget.getInteractXForTest();
        int startY = widget.getTaskRowCenterYForTest(sourceTask.getId());
        int targetY = widget.getTaskRowCenterYForTest(targetTask.getId()) - widget.getTaskItemHeightForTest() / 2;

        screen.mouseClicked(GuiTestSupport.mouseEvent(interactX, startY), false);
        screen.mouseDragged(GuiTestSupport.mouseEvent(interactX, targetY), 0, targetY - startY);
        screen.mouseReleased(GuiTestSupport.mouseEvent(interactX, targetY));
    }

    /**
     * 通过右键菜单打开任务删除确认弹窗，并完成该弹窗的初始化。
     *
     * @param minecraft 测试客户端
     * @param screen 待办主界面
     * @param task 待删除任务
     * @return 已初始化的删除确认弹窗
     */
    private static Screen openDeleteTaskConfirmScreen(FakeMinecraftClient minecraft, TodoScreen screen, Task task) {
        access(screen).openTaskContextMenuForTest(task);
        access(screen).clickLastContextMenuItemForTest();
        Screen confirmScreen = minecraft.getLastScreen();
        GuiTestSupport.assertNotNull(confirmScreen, "点击删除后应弹出确认窗口");
        GuiTestSupport.assertTrue(confirmScreen instanceof ConfirmActionScreen, "点击删除后应打开任务删除确认弹窗");
        ScreenDriver.init(minecraft, confirmScreen);
        return confirmScreen;
    }

    /**
     * 点击“清理已完成”按钮并返回确认弹窗。
     *
     * @param minecraft 假客户端
     * @param screen 待办主界面
     * @return 已初始化的清理确认弹窗
     */
    private static Screen openClearCompletedConfirmScreen(FakeMinecraftClient minecraft, TodoScreen screen) {
        Button button = access(screen).getClearCompletedButtonForTest();
        GuiTestSupport.assertNotNull(button, "存在已完成任务时应创建清理按钮");
        GuiTestSupport.assertTrue(button.isVisible(), "存在已完成任务时清理按钮应可见");
        GuiTestSupport.assertTrue(button.active, "存在已完成任务时清理按钮应可点击");
        ScreenDriver.click(button);
        Screen confirmScreen = minecraft.getLastScreen();
        GuiTestSupport.assertNotNull(confirmScreen, "点击清理后应弹出确认窗口");
        GuiTestSupport.assertTrue(confirmScreen instanceof ConfirmActionScreen, "点击清理后应打开确认弹窗");
        ScreenDriver.init(minecraft, confirmScreen);
        return confirmScreen;
    }

    /**
     * 点击确认类弹窗中的指定按钮，便于复用确认与取消流程测试。
     *
     * @param screen 弹窗界面
     * @param buttonIndex 按钮索引
     */
    private static void clickDialogButton(Screen screen, int buttonIndex) {
        List<Button> buttons = ScreenDriver.getButtons(screen);
        GuiTestSupport.assertTrue(buttonIndex >= 0 && buttonIndex < buttons.size(), "弹窗按钮索引应在可用范围内");
        ScreenDriver.click(buttons.get(buttonIndex));
    }

    /**
     * 将整型值约束在指定范围内，便于测试中复用布局基线计算。
     *
     * @param value 原始值
     * @param min 最小值
     * @param max 最大值
     * @return 约束后的值
     */
    private static int clampIntForTest(int value, int min, int max) {
        if (max < min) {
            return min;
        }
        if (value < min) {
            return min;
        }
        if (value > max) {
            return max;
        }
        return value;
    }

    private static void assertRectInsideScreen(int[] bounds, int screenWidth, int screenHeight, String message) {
        GuiTestSupport.assertTrue(bounds != null && bounds.length == 4, message + "（边界数据无效）");
        GuiTestSupport.assertTrue(bounds[0] >= 0, message + "（x 不应小于 0）");
        GuiTestSupport.assertTrue(bounds[1] >= 0, message + "（y 不应小于 0）");
        GuiTestSupport.assertTrue(bounds[2] >= 0, message + "（宽度不应小于 0）");
        GuiTestSupport.assertTrue(bounds[3] >= 0, message + "（高度不应小于 0）");
        GuiTestSupport.assertTrue(bounds[0] + bounds[2] <= screenWidth, message + "（右边界超出屏幕）");
        GuiTestSupport.assertTrue(bounds[1] + bounds[3] <= screenHeight, message + "（底边界超出屏幕）");
    }

    /**
     * 为测试客户端安装在线玩家列表。
     *
     * @param minecraft 测试客户端
     * @param players 在线玩家列表
     */
    private static void installOnlinePlayers(FakeMinecraftClient minecraft, PlayerInfo... players) {
        FakeClientConnection connection = (FakeClientConnection) minecraft.getConnection();
        connection.setOnlinePlayers(List.of(players));
    }

    /**
     * 创建一条测试用在线玩家信息。
     *
     * @param uuid 玩家 UUID
     * @param name 玩家名称
     * @return 测试玩家信息对象
     */
    private static PlayerInfo createPlayerInfo(UUID uuid, String name) {
        return GuiTestSupport.createPlayerInfo(uuid, name);
    }

    /**
     * 验证 LAN 主机保存个人任务后，重新进入单人世界仍能看到刚才保存的任务。
     */
    private static void shouldKeepPersonalTasksAfterSavingInPublishedLocalWorld() {
        GuiTestSupport.resetState();
        TodoScreenTestAccess.resetGuiStateForTest();

        FakeMinecraftClient publishedMinecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        publishedMinecraft.setLocalServer(true);
        publishedMinecraft.setIntegratedServer(createPublishedIntegratedServer());
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen publishedScreen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(publishedMinecraft, publishedScreen);
        addTaskViaInput(publishedScreen, "Published Personal Task");
        access(publishedScreen).saveTasksForTest();
        waitForTaskSaveToFinish(publishedScreen);

        GuiTestSupport.assertEquals(List.of("Published Personal Task"),
                loadLocalTaskTitlesQuietly(),
                "LAN 主机保存个人任务后应同步写入本地文件");

        TodoScreenTestAccess.resetGuiStateForTest();
        FakeMinecraftClient singleplayerMinecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        singleplayerMinecraft.setLocalServer(true);
        TodoScreen singleplayerScreen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(singleplayerMinecraft, singleplayerScreen);

        GuiTestSupport.assertEquals(List.of("Published Personal Task"),
                access(singleplayerScreen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "重新进入单人世界后应仍能看到之前保存的个人任务");
    }

    /**
     * 验证更贴近真实操作的流程。
     * 玩家从单人进入后发布局域网、保存个人任务、关闭界面，再重新进入单人世界时仍能看到原任务。
     */
    private static void shouldKeepPersonalTasksAfterPublishedLocalWorldReentryFlow() {
        GuiTestSupport.resetState();
        TodoScreenTestAccess.resetGuiStateForTest();
        // 本用例断言新增任务后先保留未保存标记再手动保存，需关闭“新增即自动保存”
        ModConfig.getInstance().setAutoSave(false);

        FakeMinecraftClient lanHostMinecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        lanHostMinecraft.setLocalServer(true);
        lanHostMinecraft.setIntegratedServer(createPublishedIntegratedServer());
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen lanHostScreen = new TodoScreen(ScreenDriver.createParentScreen("pause"));

        ScreenDriver.init(lanHostMinecraft, lanHostScreen);
        addTaskViaInput(lanHostScreen, "LAN Host Journey Task");
        GuiTestSupport.assertTrue(access(lanHostScreen).hasUnsavedChangesForTest(), "发布局域网后新增个人任务应先标记为未保存");

        access(lanHostScreen).saveTasksForTest();
        waitForTaskSaveToFinish(lanHostScreen);

        GuiTestSupport.assertNotNull(lanHostMinecraft.getLastScreen(), "保存个人任务后应关闭当前界面并返回父界面");
        GuiTestSupport.assertEquals(List.of("LAN Host Journey Task"),
                loadLocalTaskTitlesQuietly(),
                "LAN 主机保存个人任务后应同步写入本地文件");
        GuiTestSupport.assertEquals(List.of("LAN Host Journey Task"),
                loadPlayerTaskTitles(OWNER_ID),
                "LAN 主机保存个人任务后也应写入主机玩家文件");

        TodoScreenTestAccess.resetGuiStateForTest();
        FakeMinecraftClient singleplayerMinecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        singleplayerMinecraft.setLocalServer(true);
        singleplayerMinecraft.setIntegratedServer(createUnpublishedIntegratedServer());
        TodoScreen singleplayerScreen = new TodoScreen(ScreenDriver.createParentScreen("pause"));

        ScreenDriver.init(singleplayerMinecraft, singleplayerScreen);

        GuiTestSupport.assertEquals(List.of("LAN Host Journey Task"),
                access(singleplayerScreen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "退出局域网主机后重新进入单人世界仍应看到刚才保存的个人任务");
        GuiTestSupport.assertEquals(List.of("LAN Host Journey Task"),
                loadLocalTaskTitlesQuietly(),
                "重新进入单人世界后本地个人任务文件应保持最新内容");
    }

    /**
     * 安全读取本地个人任务标题列表，读取失败时返回空列表。
     * 替代已移除的 TaskStorage.loadTasksSafe，仅供 LAN 场景断言使用。
     *
     * @return 本地个人任务标题列表
     */
    private static List<String> loadLocalTaskTitlesQuietly() {
        try {
            return TodoListCommon.getTaskStorage().loadTasks().stream().map(Task::getTitle).toList();
        } catch (Exception exception) {
            return List.of();
        }
    }

    /**
     * 验证远程服务端中先改个人任务、再切团队任务并点击保存时，两侧改动都会一起提交。
     */
    private static void shouldSavePersonalAndTeamTasksWhenSavingFromTeamViewOnRemoteServer() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        TodoScreenTestAccess.resetGuiStateForTest();

        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        Project personalProject = createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-remote-save", "Remote Save Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("remote"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Remote Personal Task");
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Remote Team Task");

        access(screen).saveTasksForTest();
        waitForTaskSaveToFinish(screen);

        GuiTestSupport.assertEquals(1, ops.getReplaceAllTaskCalls().size(), "从团队视图保存时也应提交个人任务整表");
        GuiTestSupport.assertEquals(1, ops.getReplaceTeamTaskCalls().size(), "从团队视图保存时应提交团队任务整表");
        GuiTestSupport.assertEquals(List.of("Remote Personal Task"),
                ops.getReplaceAllTaskCalls().get(0).stream().map(Task::getTitle).toList(),
                "个人任务提交内容应包含刚新增的个人任务");
        GuiTestSupport.assertEquals(List.of("Remote Team Task"),
                ops.getReplaceTeamTaskCalls().get(0).stream().map(Task::getTitle).toList(),
                "团队任务提交内容应包含刚新增的团队任务");
        GuiTestSupport.assertNotNull(minecraft.getLastScreen(), "保存成功后应关闭当前界面");

        TodoScreen reopenScreen = new TodoScreen(ScreenDriver.createParentScreen("remote"));
        ScreenDriver.init(minecraft, reopenScreen);
        GuiTestSupport.assertEquals(personalProject.getId(), access(reopenScreen).getCurrentProjectForTest().getId(), "重新打开 GUI 后应仍能回到个人项目");
        GuiTestSupport.assertEquals(List.of("Remote Personal Task"),
                access(reopenScreen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "重新打开 GUI 后应能看到保存过的个人任务");
        access(reopenScreen).switchProjectForTest(teamProject);
        GuiTestSupport.assertEquals(List.of("Remote Team Task"),
                access(reopenScreen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "重新打开 GUI 后应能看到保存过的团队任务");
    }

    /**
     * 验证远程服务端中先改团队任务、再切个人任务并点击保存后，团队任务会真正持久化并在重连后恢复。
     */
    private static void shouldKeepPersonalAndTeamTasksAfterRemoteReconnectWhenSavingFromPersonalView() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        TodoScreenTestAccess.resetGuiStateForTest();

        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        Project personalProject = createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-remote-rejoin", "Remote Rejoin Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("remote"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Remote Team Persisted Task");
        access(screen).switchProjectForTest(personalProject);
        addTaskViaInput(screen, "Remote Personal Persisted Task");

        access(screen).saveTasksForTest();
        waitForTaskSaveToFinish(screen);

        GuiTestSupport.assertEquals(1, ops.getReplaceAllTaskCalls().size(), "从个人视图保存时应提交个人任务整表");
        GuiTestSupport.assertEquals(1, ops.getReplaceTeamTaskCalls().size(), "从个人视图保存时也应提交团队任务整表");

        TodoScreen sameSessionScreen = new TodoScreen(ScreenDriver.createParentScreen("remote"));
        ScreenDriver.init(minecraft, sameSessionScreen);
        GuiTestSupport.assertEquals(List.of("Remote Personal Persisted Task"),
                access(sameSessionScreen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "同一联机会话内重新打开 GUI 时应能看到保存过的个人任务");
        access(sameSessionScreen).switchProjectForTest(teamProject);
        GuiTestSupport.assertEquals(List.of("Remote Team Persisted Task"),
                access(sameSessionScreen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "同一联机会话内重新打开 GUI 时应能看到保存过的团队任务");

        RecordingClientOps reconnectOps = new RecordingClientOps();
        restoreTasksToManager(reconnectOps.getTeamTaskManager(), ops.getReplaceTeamTaskCalls().get(0));
        ClientBridge.setOps(reconnectOps);
        TodoScreenTestAccess.resetGuiStateForTest();

        FakeMinecraftClient reconnectMinecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        TodoScreen reconnectScreen = new TodoScreen(ScreenDriver.createParentScreen("remote"));
        ScreenDriver.init(reconnectMinecraft, reconnectScreen);

        GuiTestSupport.assertEquals(personalProject.getId(), access(reconnectScreen).getCurrentProjectForTest().getId(), "重连后默认应仍能进入个人项目");
        GuiTestSupport.assertEquals(List.of("Remote Personal Persisted Task"),
                access(reconnectScreen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "重连后应能从个人任务存储恢复个人任务");
        access(reconnectScreen).switchProjectForTest(teamProject);
        GuiTestSupport.assertEquals(List.of("Remote Team Persisted Task"),
                access(reconnectScreen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "重连后应能从服务端同步结果恢复团队任务");
    }

    /**
     * 验证个人任务同步包会刷新已打开的待办界面，覆盖命令清理后的 GUI 更新。
     */
    private static void shouldApplySyncedPersonalTasksToOpenGui() {
        GuiTestSupport.resetState();
        TodoScreenTestAccess.resetGuiStateForTest();

        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        Project personalProject = createDefaultPersonalProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("sync"));

        ScreenDriver.init(minecraft, screen);
        minecraft.gui.setScreen(screen);
        TodoScreen.applySyncedPersonalTasks(minecraft, List.of(createPersonalTask("Before Command Clean", personalProject.getId(), false)));
        TodoScreen.applySyncedPersonalTasks(minecraft, List.of(createPersonalTask("After Command Sync", personalProject.getId(), false)));

        GuiTestSupport.assertEquals(List.of("After Command Sync"),
                access(screen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "个人任务同步后打开中的 GUI 应替换为服务端任务列表");
        GuiTestSupport.assertEquals(List.of("After Command Sync"),
                access(screen).getFilteredTasksForTest().stream().map(Task::getTitle).toList(),
                "个人任务同步后当前待办列表应立即刷新");

        TodoScreen.applySyncedPersonalTasks(minecraft, List.of());
        GuiTestSupport.assertEquals(List.of(),
                access(screen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "task clean 清空个人任务后打开中的 GUI 应立即清空");
    }

    /**
     * 验证团队任务同步包会刷新已打开的团队待办界面。
     */
    private static void shouldApplySyncedTeamTasksToOpenGui() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        TodoScreenTestAccess.resetGuiStateForTest();

        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-command-sync", "Team Command Sync");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("sync"));

        ScreenDriver.init(minecraft, screen);
        minecraft.gui.setScreen(screen);
        access(screen).switchProjectForTest(teamProject);
        restoreTasksToManager(ops.getTeamTaskManager(), List.of(createTeamTask("Before Team Command Clean", teamProject.getId(), false)));
        TodoScreen.applySyncedTeamTasks(minecraft);
        restoreTasksToManager(ops.getTeamTaskManager(), List.of(createTeamTask("After Team Command Sync", teamProject.getId(), false)));

        TodoScreen.applySyncedTeamTasks(minecraft);

        GuiTestSupport.assertEquals(List.of("After Team Command Sync"),
                access(screen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "团队任务同步后打开中的 GUI 应替换为服务端任务列表");
        GuiTestSupport.assertEquals(List.of("After Team Command Sync"),
                access(screen).getFilteredTasksForTest().stream().map(Task::getTitle).toList(),
                "团队任务同步后当前待办列表应立即刷新");
    }

    /**
     * 验证团队任务存在本地未保存改动时，外部同步不会覆盖当前团队任务管理器。
     */
    private static void shouldIgnoreTeamSyncWhileTeamChangesAreDirty() {
        GuiTestSupport.resetState();
        TodoScreenTestAccess.resetGuiStateForTest();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-dirty-sync", "Dirty Sync Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("sync"));

        ScreenDriver.init(minecraft, screen);
        minecraft.gui.setScreen(screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        addTaskViaInput(screen, "Local Dirty Team Task");

        TodoScreen.applySyncedTeamTasks(minecraft, List.of(createTeamTask("External Team Sync Task", teamProject.getId(), false)));

        GuiTestSupport.assertEquals(List.of("Local Dirty Team Task"),
                access(screen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "团队本地脏改动存在时不应被外部同步覆盖");
    }

    /**
     * 验证团队同步包若在本地脏保存期间到达，保存完成后应等待服务端合并回包，避免先回放旧快照造成闪回。
     */
    private static void shouldWaitForAuthoritativeTeamSyncAfterDirtySaveCompletes() {
        RecordingClientOps ops = GuiTestSupport.resetState();
        TodoScreenTestAccess.resetGuiStateForTest();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-deferred-sync", "Deferred Sync Team");
        restoreTasksToManager(ops.getTeamTaskManager(), List.of(createTeamTask("Deferred Local Base", teamProject.getId(), false)));
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("sync"));

        ScreenDriver.init(minecraft, screen);
        minecraft.gui.setScreen(screen);
        access(screen).switchProjectForTest(teamProject);
        access(screen).switchToTeamAllViewForTest();
        Task task = requireTaskByTitle(screen, "Deferred Local Base");
        Task staleSyncedTask = copyTask(task);
        access(screen).selectTaskForTest(task);
        CountDownLatch saveExecutorStarted = new CountDownLatch(1);
        CountDownLatch releaseSaveExecutor = new CountDownLatch(1);
        TodoScreenTestAccess.occupyTaskSaveExecutorForTest(saveExecutorStarted, releaseSaveExecutor);
        try {
            if (!saveExecutorStarted.await(1, TimeUnit.SECONDS)) {
                throw new AssertionError("后台保存线程应在超时前被测试占用");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("等待测试占用后台保存线程时被中断", exception);
        }
        access(screen).triggerClaimTaskForTest();
        GuiTestSupport.assertTrue(access(screen).isTaskSaveInFlightForTest(), "领取后应存在待完成的团队保存");

        TodoScreen.applySyncedTeamTasks(minecraft, List.of(
                staleSyncedTask,
                createTeamTask("Deferred Remote During Save", teamProject.getId(), false)
        ));
        GuiTestSupport.assertEquals(List.of("Deferred Local Base"),
                access(screen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "保存期间收到的团队同步不应立即覆盖本地脏改动");

        releaseSaveExecutor.countDown();
        waitForTaskSaveToFinish(screen);

        Task locallySavedTask = requireTaskByTitle(screen, "Deferred Local Base");
        GuiTestSupport.assertEquals(OWNER_ID.toString(), locallySavedTask.getAssigneeUuid(), "保存完成后不应先回放旧同步导致领取状态闪回");
        GuiTestSupport.assertEquals(List.of("Deferred Local Base"),
                access(screen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "保存完成后应等待服务端合并后的权威同步，而不是立即应用旧同步");

        TodoScreen.applySyncedTeamTasks(minecraft, List.of(
                copyTask(locallySavedTask),
                createTeamTask("Deferred Remote During Save", teamProject.getId(), false)
        ));

        GuiTestSupport.assertEquals(List.of("Deferred Local Base", "Deferred Remote During Save"),
                access(screen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "收到服务端合并回包后应再应用包含双方改动的权威结果");
    }

    /**
     * 验证后台保存回调缺少 Minecraft 实例时，也会释放保存中状态，避免界面状态永久卡住。
     */
    private static void shouldClearTaskSaveInFlightWhenMinecraftMissing() {
        GuiTestSupport.resetState();
        TodoScreenTestAccess.resetGuiStateForTest();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("missing-minecraft"));

        access(screen).startNoopBackgroundTaskSaveWithoutMinecraftForTest();

        waitForTaskSaveToFinish(screen);
    }

    /**
     * 创建一个已发布 LAN 的测试集成服。
     *
     * @return 已发布状态的测试集成服
     */
    private static PublishedIntegratedServer createPublishedIntegratedServer() {
        PublishedIntegratedServer server = GuiTestSupport.allocate(PublishedIntegratedServer.class);
        server.setTestPublished(true);
        return server;
    }

    /**
     * 创建一个未发布 LAN 的测试集成服。
     *
     * @return 未发布状态的测试集成服
     */
    private static PublishedIntegratedServer createUnpublishedIntegratedServer() {
        PublishedIntegratedServer server = GuiTestSupport.allocate(PublishedIntegratedServer.class);
        server.setTestPublished(false);
        return server;
    }

    /**
     * 读取指定玩家文件中的个人任务标题。
     *
     * @param playerId 玩家 UUID
     * @return 玩家文件中的个人任务标题列表
     */
    private static List<String> loadPlayerTaskTitles(UUID playerId) {
        try {
            return TodoListCommon.getTaskStorage().loadPlayerTasks(playerId).stream().map(Task::getTitle).toList();
        } catch (Exception e) {
            throw new IllegalStateException("读取玩家个人任务失败", e);
        }
    }

    /**
     * 将任务列表复制回指定任务管理器，模拟重连后服务端重新同步团队任务。
     *
     * @param manager 目标任务管理器
     * @param tasks 需要恢复的任务列表
     */
    private static void restoreTasksToManager(com.todolist.task.TaskManager manager, List<Task> tasks) {
        if (manager == null) {
            return;
        }
        manager.clearAll();
        if (tasks == null) {
            return;
        }
        for (Task task : tasks) {
            manager.addTask(copyTask(task));
        }
    }

    /**
     * 读取当前界面的个人任务管理器，供模拟本地持久化快照回放时复用。
     *
     * @param screen 目标界面
     * @return 当前个人任务管理器
     */
    private static com.todolist.task.TaskManager readPersonalTaskManager(TodoScreen screen) {
        try {
            java.lang.reflect.Field field = TodoScreen.class.getDeclaredField("personalTaskManager");
            field.setAccessible(true);
            return (com.todolist.task.TaskManager) field.get(screen);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("读取个人任务管理器失败", e);
        }
    }

    /**
     * 复制一条任务，避免不同测试阶段共享同一个任务对象引用。
     *
     * @param task 原始任务
     * @return 复制后的任务
     */
    /**
     * 验证个人空间只显示“我的”视图，并保持当前视图为“我的”。
     */
    private static void shouldShowOnlyMyViewInPersonalSpaceUtf8() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);

        GuiTestSupport.assertEquals("PERSONAL", access(screen).getCurrentSpaceModeNameForTest(), "默认个人项目下应解析为个人空间");
        GuiTestSupport.assertEquals(List.of("MY"), access(screen).getVisibleTaskViewOptionNamesForTest(), "个人空间应只显示“我的”视图");
        GuiTestSupport.assertEquals("MY", access(screen).getCurrentTaskViewOptionNameForTest(), "个人空间当前视图应为“我的”");
    }

    /**
     * 验证团队空间会暴露“待分配 / 全部 / 我的”三个视图，并默认落在“待分配”。
     */
    private static void shouldShowUnassignedAllAndMineViewsInTeamSpaceUtf8() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-dev", "Dev Team");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);

        GuiTestSupport.assertEquals("TEAM", access(screen).getCurrentSpaceModeNameForTest(), "切换团队项目后应解析为团队空间");
        GuiTestSupport.assertEquals(List.of("UNASSIGNED", "ALL", "MY"), access(screen).getVisibleTaskViewOptionNamesForTest(), "团队空间应显示三个团队视图");
        GuiTestSupport.assertEquals("UNASSIGNED", access(screen).getCurrentTaskViewOptionNameForTest(), "团队空间默认视图应为“待分配”");
    }

    /**
     * 验证团队“全部”视图会展示当前项目下的全部任务。
     */
    private static void shouldShowAllProjectTasksInTeamAllViewUtf8() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-all-view", "Team All View");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "Unassigned");
        addTaskViaInput(screen, "Mine");
        addTaskViaInput(screen, "Others");
        List<Task> teamTasks = access(screen).getCurrentManagerTasksForTest();
        Task unassigned = teamTasks.stream().filter(task -> "Unassigned".equals(task.getTitle())).findFirst()
                .orElseThrow(() -> new AssertionError("应能找到 Unassigned 任务"));
        Task mine = teamTasks.stream().filter(task -> "Mine".equals(task.getTitle())).findFirst()
                .orElseThrow(() -> new AssertionError("应能找到 Mine 任务"));
        Task others = teamTasks.stream().filter(task -> "Others".equals(task.getTitle())).findFirst()
                .orElseThrow(() -> new AssertionError("应能找到 Others 任务"));
        mine.setAssigneeUuid(OWNER_ID.toString());
        mine.setAssigneeName("owner");
        others.setAssigneeUuid(ALICE_ID.toString());
        others.setAssigneeName("alice");

        access(screen).switchToTeamAllViewForTest();

        List<String> titles = access(screen).getFilteredTasksForTest().stream().map(Task::getTitle).toList();
        GuiTestSupport.assertEquals("ALL", access(screen).getCurrentTaskViewOptionNameForTest(), "切换后当前任务视图应为“全部”");
        GuiTestSupport.assertTrue(titles.contains("Unassigned"), "团队全部视图应展示未分配任务");
        GuiTestSupport.assertTrue(titles.contains("Mine"), "团队全部视图应展示分配给自己的任务");
        GuiTestSupport.assertTrue(titles.contains("Others"), "团队全部视图应展示分配给其他成员的任务");
    }

    /**
     * 验证团队成员在“全部”视图下会复用“待分配”视图的新增权限逻辑。
     */
    private static void shouldAllowMemberAddTaskInTeamAllViewWhenProjectSettingEnabledUtf8() {
        GuiTestSupport.resetState();
        // 本用例断言新增任务后保留未保存标记，需关闭“新增即自动保存”避免标记被立即清除
        ModConfig.getInstance().setAutoSave(false);
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project memberProject = createExternalTeamProject("team-all-member-create", "Team All Member Create");
        memberProject.addMember(OWNER_ID.toString(), Project.ProjectRole.MEMBER, "owner");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(memberProject);
        access(screen).switchToTeamAllViewForTest();

        addTaskViaInput(screen, "Blocked In Team All");
        GuiTestSupport.assertEquals(0, access(screen).getCurrentManagerTasksForTest().size(), "未开启允许成员创建时，团队全部视图不应允许普通成员新增任务");
        GuiTestSupport.assertEquals(1, access(screen).getNotificationCountForTest(), "被权限拦截时应显示提示");

        memberProject.setAllowMemberCreate(true);
        addTaskViaInput(screen, "Allowed In Team All");

        GuiTestSupport.assertEquals(
                List.of("Allowed In Team All"),
                access(screen).getCurrentManagerTasksForTest().stream().map(Task::getTitle).toList(),
                "开启允许成员创建后，团队全部视图应允许普通成员新增任务"
        );
        GuiTestSupport.assertTrue(access(screen).hasUnsavedChangesForTest(), "新增团队任务后应标记存在未保存改动");
    }

    /**
     * 验证折叠未完成分组不会改变当前空间与任务视图。
     */
    private static void shouldToggleActiveSectionWithoutChangingCurrentViewUtf8() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-active-toggle", "Team Active Toggle");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        addTaskViaInput(screen, "A1");
        addTaskViaInput(screen, "A2");
        String originalSpaceMode = access(screen).getCurrentSpaceModeNameForTest();
        String originalTaskView = access(screen).getCurrentTaskViewOptionNameForTest();
        int[] taskListBounds = access(screen).getTaskListBoundsForTest();
        int headerClickX = taskListBounds[0] + 10;
        int activeHeaderClickY = access(screen).getTaskListWidgetForTest().getSectionHeaderCenterYForTest("active");

        GuiTestSupport.assertTrue(access(screen).isActiveSectionExpandedForTest(), "默认情况下未完成分组应处于展开状态");

        screen.mouseClicked(GuiTestSupport.mouseEvent(headerClickX, activeHeaderClickY), false);

        GuiTestSupport.assertFalse(access(screen).isActiveSectionExpandedForTest(), "切换后未完成分组应收起");
        GuiTestSupport.assertEquals(originalSpaceMode, access(screen).getCurrentSpaceModeNameForTest(), "切换未完成分组不应改变当前空间");
        GuiTestSupport.assertEquals(originalTaskView, access(screen).getCurrentTaskViewOptionNameForTest(), "切换未完成分组不应改变当前任务视图");
    }

    /**
     * 验证折叠已完成分组不会改变当前空间与任务视图。
     */
    private static void shouldToggleCompletedSectionWithoutChangingCurrentViewUtf8() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        Project teamProject = createTeamProject("team-completed-toggle", "Team Completed Toggle");
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        access(screen).switchProjectForTest(teamProject);
        String originalSpaceMode = access(screen).getCurrentSpaceModeNameForTest();
        String originalTaskView = access(screen).getCurrentTaskViewOptionNameForTest();

        GuiTestSupport.assertFalse(access(screen).isCompletedSectionExpandedForTest(), "默认情况下已完成分组应处于收起状态");

        access(screen).toggleCompletedSectionForTest();

        GuiTestSupport.assertTrue(access(screen).isCompletedSectionExpandedForTest(), "切换后已完成分组应展开");
        GuiTestSupport.assertEquals(originalSpaceMode, access(screen).getCurrentSpaceModeNameForTest(), "切换已完成分组不应改变当前空间");
        GuiTestSupport.assertEquals(originalTaskView, access(screen).getCurrentTaskViewOptionNameForTest(), "切换已完成分组不应改变当前任务视图");

        access(screen).toggleCompletedSectionForTest();

        GuiTestSupport.assertFalse(access(screen).isCompletedSectionExpandedForTest(), "再次切换后已完成分组应恢复收起");
        GuiTestSupport.assertEquals(originalTaskView, access(screen).getCurrentTaskViewOptionNameForTest(), "反复切换已完成分组也不应改变当前任务视图");
    }

    /**
     * 验证保存和取消按钮位于底部独立一行，并在整个 GUI 底部水平居中。
     */
    private static void shouldKeepBottomActionButtonsCenteredAboveQuickAddUtf8() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        GuiTestSupport.initScreen(minecraft, screen, 420, 250);

        int[] saveBounds = access(screen).getSaveButtonBoundsForTest();
        int[] cancelBounds = access(screen).getCancelButtonBoundsForTest();
        int[] quickAddBounds = access(screen).getQuickAddFieldBoundsForTest();
        int[] taskListBounds = access(screen).getTaskListBoundsForTest();
        int actionsCenterX = (saveBounds[0] + cancelBounds[0] + cancelBounds[2]) / 2;
        int screenCenterX = 420 / 2;
        int buttonsBottom = Math.max(saveBounds[1] + saveBounds[3], cancelBounds[1] + cancelBounds[3]);

        GuiTestSupport.assertTrue(taskListBounds[1] + taskListBounds[3] <= quickAddBounds[1], "任务列表应位于底部快速新增输入框上方");
        GuiTestSupport.assertTrue(quickAddBounds[1] + quickAddBounds[3] <= saveBounds[1], "保存按钮应位于底部快速新增输入框下方");
        GuiTestSupport.assertTrue(quickAddBounds[1] + quickAddBounds[3] <= cancelBounds[1], "取消按钮应位于底部快速新增输入框下方");
        GuiTestSupport.assertTrue(Math.abs(actionsCenterX - screenCenterX) <= 2, "保存和取消按钮应在整个GUI底部保持水平居中");
        GuiTestSupport.assertTrue(250 - buttonsBottom <= 12, "保存和取消按钮应贴近整个GUI底部");
    }

    /**
     * 验证标题与描述输入框在点击详情区空白时会失焦，但不会清空当前选中任务。
     */
    private static void shouldBlurDetailInputsWhenClickingOutsideFieldsUtf8() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Focusable Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);
        access(screen).beginDetailTitleEditingForTest();

        int[] detailBounds = access(screen).getDetailPanelBoundsForTest();
        int[] titleBounds = access(screen).getDetailTitleFieldBoundsForTest();
        int[] descBounds = access(screen).getDescFieldBoundsForTest();
        int blankX = detailBounds[0] + 10;
        int blankY = Math.min(detailBounds[1] + detailBounds[3] - 10, titleBounds[1] + titleBounds[3] + 4);
        if (blankY >= descBounds[1]) {
            blankY = descBounds[1] - 4;
        }

        GuiTestSupport.assertTrue(access(screen).getTitleFieldForTest().isFocused(), "开始编辑后标题输入框应获取焦点");

        screen.mouseClicked(GuiTestSupport.mouseEvent(blankX, blankY), false);

        GuiTestSupport.assertFalse(access(screen).getTitleFieldForTest().isFocused(), "点击标题框外后标题输入框应失焦");
        GuiTestSupport.assertEquals(task.getId(), access(screen).getSelectedTaskForTest().getId(), "点击详情区空白时不应清空当前选中任务");

        access(screen).getDescFieldForTest().setFocused(true);
        screen.mouseClicked(GuiTestSupport.mouseEvent(blankX, blankY), false);

        GuiTestSupport.assertFalse(access(screen).getDescFieldForTest().isFocused(), "点击描述框外后描述输入框应失焦");
        GuiTestSupport.assertEquals(task.getId(), access(screen).getSelectedTaskForTest().getId(), "描述框失焦时也不应清空当前选中任务");
    }

    /**
     * 验证快速新增行的「材料反推」按钮属于编辑区：点击它不应清空当前选中任务。
     */
    private static void shouldKeepTaskSelectionWhenClickingMaterialButtonUtf8() {
        GuiTestSupport.resetState();
        FakeMinecraftClient minecraft = GuiTestSupport.createMinecraft(OWNER_ID, "owner", false);
        createDefaultPersonalProject();
        createDefaultTeamProject();
        TodoScreen screen = new TodoScreen(ScreenDriver.createParentScreen("parent"));

        ScreenDriver.init(minecraft, screen);
        addTaskViaInput(screen, "Material Entry Task");
        Task task = access(screen).getFilteredTasksForTest().get(0);
        access(screen).selectTaskForTest(task);

        int[] bounds = access(screen).getQuickAddMaterialButtonBoundsForTest();
        int centerX = bounds[0] + Math.max(1, bounds[2] / 2);
        int centerY = bounds[1] + Math.max(1, bounds[3] / 2);

        screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(centerX, centerY, new net.minecraft.client.input.MouseButtonInfo(1, 0)), false);

        GuiTestSupport.assertEquals(task.getId(), access(screen).getSelectedTaskForTest().getId(),
                "点击材料反推按钮不应清空当前选中任务");
    }

    private static Task copyTask(Task task) {
        return task == null ? null : Task.fromNbt(task.toNbt());
    }

    /**
     * 通过详情区按钮创建一个空白子任务，并返回其父任务。
     *
     * @param screen 目标界面
     * @param parentTitle 父任务标题
     * @return 父任务
     */
    private static Task createEmptySubtaskViaDetailButton(TodoScreen screen, String parentTitle) {
        boolean autoSaveBefore = ModConfig.getInstance().isAutoSave();
        ModConfig.getInstance().setAutoSave(true);
        addTaskViaInput(screen, parentTitle);
        waitForTaskSaveToFinish(screen);
        ModConfig.getInstance().setAutoSave(autoSaveBefore);
        Task parent = requireTaskByTitle(screen, parentTitle);
        TaskListWidget widget = access(screen).getTaskListWidgetForTest();
        int clickX = widget.getInteractXForTest(parent.getId());
        int clickY = widget.getTaskRowCenterYForTest(parent.getId());
        screen.mouseClicked(GuiTestSupport.mouseEvent(clickX, clickY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(clickX, clickY));

        int[] addSubtaskButtonBounds = access(screen).getAddSubtaskButtonBoundsForTest();
        int buttonCenterX = addSubtaskButtonBounds[0] + addSubtaskButtonBounds[2] / 2;
        int buttonCenterY = addSubtaskButtonBounds[1] + addSubtaskButtonBounds[3] / 2;
        screen.mouseClicked(GuiTestSupport.mouseEvent(buttonCenterX, buttonCenterY), false);
        screen.mouseReleased(GuiTestSupport.mouseEvent(buttonCenterX, buttonCenterY));

        Task selected = access(screen).getSelectedTaskForTest();
        GuiTestSupport.assertTrue(selected != null && selected.isSubtask(), "创建空白子任务后应先进入子任务详情编辑态");
        GuiTestSupport.assertEquals("", access(screen).getTitleFieldForTest().getValue(), "空白子任务标题应初始化为空");
        return parent;
    }

    /**
     * 断言当前任务管理器中只剩指定父任务。
     *
     * @param screen 目标界面
     * @param parent 预期保留的父任务
     * @param message 断言提示
     */
    private static void assertOnlyParentTaskRemains(TodoScreen screen, Task parent, String message) {
        List<Task> tasks = access(screen).getManagedTasksForTest();
        GuiTestSupport.assertEquals(1, tasks.size(), message);
        GuiTestSupport.assertEquals(parent.getId(), tasks.get(0).getId(), message + "，且保留项应为原父任务");
    }

    /**
     * 用于 GUI 回归测试的 IntegratedServer 替身。
     * 允许直接控制是否模拟已发布 LAN。
     */
    private static final class PublishedIntegratedServer extends IntegratedServer {
        private boolean testPublished;

        /**
         * 仅为满足父类构造参数而保留。
         * 测试中通过 Unsafe 分配对象，不会真正走到这条路径。
         */
        private PublishedIntegratedServer() {
            super(null, null, null, null, null, java.util.Optional.empty(), null, null);
        }

        /**
         * 返回当前测试集成服是否模拟为已发布 LAN。
         *
         * @return true 表示模拟已发布 LAN
         */
        @Override
        public boolean isPublished() {
            return testPublished;
        }

        /**
         * 设置当前测试集成服的发布状态。
         *
         * @param published 是否模拟为已发布 LAN
         */
        void setTestPublished(boolean published) {
            this.testPublished = published;
        }
    }
}
