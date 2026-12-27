package org.telegram.fishgram;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;

import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;

/**
 * Puts a note about a local donation into the chat on this phone. It uses the same local-only
 * service message that Telegram uses for "You joined this channel", so nothing is sent to the
 * server. Every note says that it is local.
 */
final class LocalChat {

    private LocalChat() {}

    /** Returns the local message id, or 0 when this chat cannot show the note. */
    static int post(int account, long peerId, LocalDonations.Gift gift, String note) {
        final AccountInstance instance = AccountInstance.getInstance(account);
        final MessagesController controller = instance.getMessagesController();
        // Without an existing chat this would add a new one to the chat list.
        if (controller.dialogs_dict.get(peerId) == null || ChatObject.isForum(account, peerId)) {
            return 0;
        }

        final TLRPC.TL_messageService message = new TLRPC.TL_messageService();
        message.flags = TLRPC.MESSAGE_FLAG_HAS_FROM_ID;
        message.local_id = message.id = instance.getUserConfig().getNewMessageId();
        message.date = instance.getConnectionsManager().getCurrentTime();
        message.from_id = new TLRPC.TL_peerUser();
        message.from_id.user_id = instance.getUserConfig().getClientUserId();
        message.peer_id = controller.getPeer(peerId);
        message.dialog_id = peerId;
        message.action = new TLRPC.TL_messageActionCustomAction();
        message.action.message = text(account, peerId, gift, note);
        instance.getUserConfig().saveConfig(false);

        final ArrayList<TLRPC.Message> messages = new ArrayList<>();
        messages.add(message);
        final ArrayList<MessageObject> objects = new ArrayList<>();
        objects.add(new MessageObject(account, message, true, false));

        instance.getMessagesStorage().putMessages(messages, true, true, false, 0, 0, 0);
        controller.updateInterfaceWithMessages(peerId, objects, 0);
        instance.getNotificationCenter().postNotificationName(NotificationCenter.dialogsNeedReload);
        return message.id;
    }

    static void delete(int account, long peerId, ArrayList<Integer> messageIds) {
        if (!messageIds.isEmpty()) {
            MessagesController.getInstance(account).deleteMessages(messageIds, null, null, peerId, 0, false, 0, true);
        }
    }

    private static String text(int account, long peerId, LocalDonations.Gift gift, String note) {
        final StringBuilder sb = new StringBuilder(gift.emoji).append(' ');
        sb.append(formatString(R.string.FishChatNote, LocalDonations.peerName(account, peerId), gift.title, Integer.toString(gift.price)));
        if (!TextUtils.isEmpty(note)) {
            sb.append("\n\u201C").append(note.trim()).append('\u201D');
        }
        return sb.append('\n').append(getString(R.string.FishChatLocal)).toString();
    }
}
