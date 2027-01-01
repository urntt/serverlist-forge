package com.urntt.serverlist.config;

import com.urntt.serverlist.ui.ListButton;
import com.urntt.serverlist.ui.ListText;
import com.urntt.serverlist.ui.ListTextField;
import com.urntt.serverlist.ui.WidgetListScreen;
import com.urntt.serverlist.ui.WidgetRowList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

/**
 * Edits the keywords that a disconnect reason must contain for automatic reconnecting. Done saves them; Cancel and
 * Escape discard the changes.
 */
public final class ReconnectKeywordsScreen extends WidgetListScreen {
	public static final int ADD_BUTTON_ID = 0;
	public static final int RESET_BUTTON_ID = 1;
	public static final int DONE_BUTTON_ID = 2;
	public static final int CANCEL_BUTTON_ID = 3;
	private static final int BUTTON_WIDTH = 150;
	private static final int BUTTON_SPACING = 8;
	private static final int REMOVE_WIDTH = 20;
	private static final int GAP = 4;
	/** Enough for a sentence of a kick message. */
	private static final int MAX_LENGTH = 256;

	private final ServerListConfig config;
	private final List<String> keywords;

	ReconnectKeywordsScreen(final GuiScreen parent, final ServerListConfig config) {
		super(parent, SettingKeys.KEYWORDS_TITLE);
		this.config = config;
		this.keywords = new ArrayList<>(config.reconnectKeywords());
	}

	@Override
	protected List<WidgetRowList.Row> createRows() {
		List<WidgetRowList.Row> rows = new ArrayList<>();
		ListText explanation = ListText.note(WidgetRowList.CONTENT_WIDTH, SettingKeys.KEYWORDS_EXPLANATION);
		rows.add(new WidgetRowList.Row(explanation.height() + 2 * GAP).add(explanation, 0, 0));
		for (int i = 0; i < this.keywords.size(); i++) {
			rows.add(this.keywordRow(i));
		}
		return rows;
	}

	private WidgetRowList.Row keywordRow(final int index) {
		int fieldWidth = WidgetRowList.CONTENT_WIDTH - REMOVE_WIDTH - GAP;
		ListTextField field = new ListTextField(fieldWidth, MAX_LENGTH, I18n.format(SettingKeys.KEYWORDS_HINT),
				this.keywords.get(index), text -> true, text -> this.keywords.set(index, text));
		ListButton remove = ListButton.labelled(REMOVE_WIDTH, "✕", SettingKeys.KEYWORDS_REMOVE, () -> {
			this.keywords.remove(index);
			this.rebuildRows();
		});
		return new WidgetRowList.Row(WidgetRowList.LINE_HEIGHT).add(field, 0, 0).add(remove, fieldWidth + GAP, 0);
	}

	private void editLastKeyword() {
		// The explanation comes before the keywords.
		WidgetRowList.Row row = this.list().rows().get(this.keywords.size());
		this.list().showRow(row);
		((ListTextField) row.widgets().get(0)).field().setFocused(true);
	}

	@Override
	protected int footerRows() {
		return 2;
	}

	@Override
	protected void addFooterButtons() {
		this.addFooterButton(ADD_BUTTON_ID, 0, 2, 1, BUTTON_WIDTH, BUTTON_SPACING, SettingKeys.KEYWORDS_ADD);
		this.addFooterButton(RESET_BUTTON_ID, 1, 2, 1, BUTTON_WIDTH, BUTTON_SPACING, SettingKeys.KEYWORDS_RESET);
		this.addFooterButton(DONE_BUTTON_ID, 0, 2, 0, BUTTON_WIDTH, BUTTON_SPACING, "gui.done");
		this.addFooterButton(CANCEL_BUTTON_ID, 1, 2, 0, BUTTON_WIDTH, BUTTON_SPACING, "gui.cancel");
	}

	@Override
	protected void actionPerformed(final GuiButton button) {
		switch (button.id) {
			case ADD_BUTTON_ID:
				this.keywords.add("");
				this.rebuildRows();
				this.editLastKeyword();
				break;
			case RESET_BUTTON_ID:
				this.keywords.clear();
				this.keywords.addAll(ReconnectRules.DEFAULT_KEYWORDS);
				this.rebuildRows();
				break;
			case DONE_BUTTON_ID:
				this.config.setReconnectKeywords(this.keywords);
				this.close();
				break;
			case CANCEL_BUTTON_ID:
				this.close();
				break;
			default:
				break;
		}
	}
}
