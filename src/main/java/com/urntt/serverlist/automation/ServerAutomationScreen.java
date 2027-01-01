package com.urntt.serverlist.automation;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.config.SettingKeys;
import com.urntt.serverlist.ui.ListButton;
import com.urntt.serverlist.ui.ListSlider;
import com.urntt.serverlist.ui.ListText;
import com.urntt.serverlist.ui.ListTextField;
import com.urntt.serverlist.ui.RowWidget;
import com.urntt.serverlist.ui.WidgetListScreen;
import com.urntt.serverlist.ui.WidgetRowList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.I18n;

/**
 * Edits the automatic reconnecting choice and the join actions of one server.
 *
 * <p>Done writes them to the {@link ServerData} the Add/Edit Server screen works on, which that screen's own Done saves
 * and its Cancel discards. Cancel and Escape discard the changes made here.
 */
public final class ServerAutomationScreen extends WidgetListScreen {
	public static final int DONE_BUTTON_ID = 0;
	public static final int CANCEL_BUTTON_ID = 1;
	/** Enough for any lobby, and a bound for what a servers.dat entry can grow to. */
	private static final int MAX_ACTIONS = 20;
	/** The rows before the first action: the reconnect choice and the trigger. */
	private static final int ROWS_BEFORE_ACTIONS = 2;

	private static final int WIDTH = WidgetRowList.CONTENT_WIDTH;
	private static final int GAP = 4;
	private static final int SMALL_BUTTON_WIDTH = 20;
	private static final int SMALL_BUTTON_STEP = SMALL_BUTTON_WIDTH + GAP;
	private static final int DELAY_WIDTH = 102;
	private static final int TYPE_WIDTH = WIDTH - 3 * SMALL_BUTTON_STEP;
	private static final int VALUE_WIDTH = WIDTH - DELAY_WIDTH - GAP;
	/** An action takes two lines of widgets, with a wider gap to the next action. */
	private static final int ACTION_ROW_HEIGHT = 2 * BUTTON_HEIGHT + 3 * GAP;
	private static final int SECOND_LINE_Y = BUTTON_HEIGHT + GAP / 2;
	private static final int FOOTER_BUTTON_WIDTH = 150;
	private static final int FOOTER_BUTTON_SPACING = 8;

	private final ServerData server;
	private final List<ActionDraft> drafts = new ArrayList<>();
	private ReconnectOverride reconnect;
	private JoinTrigger trigger;
	private GuiButton doneButton;

	public ServerAutomationScreen(final GuiScreen parent, final ServerData server) {
		super(parent, AutomationKeys.TITLE);
		this.server = server;
		ServerAutomation automation = ServerAutomation.of(server);
		this.reconnect = automation.reconnect();
		this.trigger = automation.trigger();
		automation.actions().forEach(action -> this.drafts.add(new ActionDraft(action)));
	}

	@Override
	protected List<WidgetRowList.Row> createRows() {
		boolean globalReconnect = ServerListMod.settings().autoReconnect();
		List<WidgetRowList.Row> rows = new ArrayList<>();
		rows.add(line(ListButton.cycle(WIDTH, I18n.format(AutomationKeys.RECONNECT), Arrays.asList(ReconnectOverride.values()),
				this.reconnect, value -> value.label(globalReconnect), value -> AutomationKeys.RECONNECT + AutomationKeys.TOOLTIP,
				value -> this.reconnect = value)));
		rows.add(line(ListButton.cycle(WIDTH, I18n.format(AutomationKeys.TRIGGER), Arrays.asList(JoinTrigger.values()),
				this.trigger, value -> I18n.format(value.labelKey()), JoinTrigger::tooltipKey, value -> this.trigger = value)));
		for (int i = 0; i < this.drafts.size(); i++) {
			rows.add(this.actionRow(i));
		}
		rows.add(line(ListButton.action(WIDTH, AutomationKeys.ADD, null, this::addAction)
				.active(this.drafts.size() < MAX_ACTIONS)));
		rows.add(note(AutomationKeys.PLAIN_TEXT));
		if (!ServerListMod.settings().joinActions()) {
			rows.add(note(AutomationKeys.JOIN_ACTIONS_OFF));
		}
		this.updateDoneButton();
		return rows;
	}

	private static WidgetRowList.Row line(final RowWidget widget) {
		return new WidgetRowList.Row(WidgetRowList.LINE_HEIGHT).add(widget, 0, 0);
	}

	private static WidgetRowList.Row note(final String key) {
		ListText text = ListText.note(WIDTH, key);
		return new WidgetRowList.Row(text.height() + 2 * GAP).add(text, 0, GAP);
	}

	private WidgetRowList.Row actionRow(final int index) {
		ActionDraft draft = this.drafts.get(index);
		ListButton type = ListButton.cycle(TYPE_WIDTH, I18n.format(AutomationKeys.ACTION, index + 1),
				Arrays.asList(JoinAction.Type.values()), draft.type, value -> I18n.format(value.labelKey()),
				JoinAction.Type::tooltipKey, value -> {
					draft.type = value;
					this.rebuildRows();
				});
		ListButton up = ListButton.labelled(SMALL_BUTTON_WIDTH, "▲", AutomationKeys.MOVE_UP, () -> this.moveAction(index, index - 1))
				.active(index > 0);
		ListButton down = ListButton.labelled(SMALL_BUTTON_WIDTH, "▼", AutomationKeys.MOVE_DOWN,
				() -> this.moveAction(index, index + 1)).active(index < this.drafts.size() - 1);
		ListButton remove = ListButton.labelled(SMALL_BUTTON_WIDTH, "✕", AutomationKeys.REMOVE, () -> {
			this.drafts.remove(index);
			this.rebuildRows();
		});

		String hint = draft.type.usesSlot()
				? I18n.format(AutomationKeys.SLOT_HINT, draft.type.slots())
				: I18n.format(AutomationKeys.TEXT_HINT);
		ListTextField value = new ListTextField(VALUE_WIDTH, JoinAction.MAX_TEXT_LENGTH, hint, draft.value(),
				text -> draft.isValid(), text -> {
					draft.setValue(text);
					this.updateDoneButton();
				});
		ListSlider delay = new ListSlider(DELAY_WIDTH, AutomationKeys.DELAY, AutomationKeys.DELAY + AutomationKeys.TOOLTIP, 0,
				JoinAction.MAX_DELAY_SECONDS, draft.delaySeconds, seconds -> I18n.format(SettingKeys.SECONDS, seconds),
				seconds -> draft.delaySeconds = seconds);

		return new WidgetRowList.Row(ACTION_ROW_HEIGHT)
				.add(type, 0, 0)
				.add(up, TYPE_WIDTH + GAP, 0)
				.add(down, TYPE_WIDTH + GAP + SMALL_BUTTON_STEP, 0)
				.add(remove, TYPE_WIDTH + GAP + 2 * SMALL_BUTTON_STEP, 0)
				.add(value, 0, SECOND_LINE_Y)
				.add(delay, VALUE_WIDTH + GAP, SECOND_LINE_Y);
	}

	private void addAction() {
		this.drafts.add(new ActionDraft());
		this.rebuildRows();
		this.showAction(this.drafts.size() - 1);
		this.valueField(this.drafts.size() - 1).field().setFocused(true);
	}

	private void moveAction(final int from, final int to) {
		Collections.swap(this.drafts, from, to);
		this.rebuildRows();
		this.showAction(to);
	}

	private void showAction(final int index) {
		this.list().showRow(this.list().rows().get(ROWS_BEFORE_ACTIONS + index));
	}

	/** The text field of an action, counted from 0. */
	public ListTextField valueField(final int index) {
		for (RowWidget widget : this.list().rows().get(ROWS_BEFORE_ACTIONS + index).widgets()) {
			if (widget instanceof ListTextField) {
				return (ListTextField) widget;
			}
		}
		throw new IllegalStateException("Action " + index + " has no text field");
	}

	private void updateDoneButton() {
		this.doneButton.enabled = this.drafts.stream().allMatch(ActionDraft::isValid);
	}

	@Override
	protected void addFooterButtons() {
		this.doneButton = this.addFooterButton(DONE_BUTTON_ID, 0, 2, 0, FOOTER_BUTTON_WIDTH, FOOTER_BUTTON_SPACING, "gui.done");
		this.addFooterButton(CANCEL_BUTTON_ID, 1, 2, 0, FOOTER_BUTTON_WIDTH, FOOTER_BUTTON_SPACING, "gui.cancel");
	}

	@Override
	protected void actionPerformed(final GuiButton button) {
		if (button.id == DONE_BUTTON_ID) {
			List<JoinAction> actions = new ArrayList<>();
			this.drafts.forEach(draft -> actions.add(draft.toAction()));
			new ServerAutomation(this.reconnect, this.trigger, actions).applyTo(this.server);
			this.close();
		} else if (button.id == CANCEL_BUTTON_ID) {
			this.close();
		}
	}

	/**
	 * An action being edited. The text and the slot are kept apart, so trying another type does not lose them.
	 */
	private static final class ActionDraft {
		private JoinAction.Type type = JoinAction.Type.SEND_TEXT;
		private String text = "";
		private String slot = "";
		private int delaySeconds = 1;

		private ActionDraft() {
		}

		private ActionDraft(final JoinAction action) {
			this.type = action.type();
			this.delaySeconds = action.delaySeconds();
			this.setValue(action.value());
		}

		private String value() {
			return this.type.usesSlot() ? this.slot : this.text;
		}

		private void setValue(final String value) {
			if (this.type.usesSlot()) {
				this.slot = value;
			} else {
				this.text = value;
			}
		}

		private boolean isValid() {
			return this.toAction().isValid();
		}

		private JoinAction toAction() {
			return new JoinAction(this.type, this.value(), this.delaySeconds);
		}
	}
}
