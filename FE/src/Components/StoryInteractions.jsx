import { useState } from "react";
import { getApiErrorMessage } from "../api/http";
import { getStoryReactions, removeStoryReaction, replyToStory, setStoryReaction } from "../api/stories";
import { toUserView } from "../api/adapters";
import { useAuth } from "../context/auth";
import { REACTIONS, reactionCounts, reactionOf } from "../utils/reactions";

function storyOwnerId(story) {
  return story?.authorId ?? story?.authorProfile?.id ?? story?.author?.id ?? null;
}

function StoryInteractions({ story, onStoryChange }) {
  const { user } = useAuth();
  const isOwn = storyOwnerId(story) != null && String(storyOwnerId(story)) === String(user?.id);
  const [reply, setReply] = useState("");
  const [sending, setSending] = useState(false);
  const [notice, setNotice] = useState("");
  const [reactors, setReactors] = useState(null);
  const [loadingReactors, setLoadingReactors] = useState(false);

  const react = async (type) => {
    try {
      const result = story.currentUserReaction === type
        ? await removeStoryReaction(story.id)
        : await setStoryReaction(story.id, type);
      onStoryChange(result);
      setNotice("");
    } catch (error) {
      setNotice(getApiErrorMessage(error));
    }
  };

  const sendReply = async (event) => {
    event.preventDefault();
    const content = reply.trim();
    if (!content || sending) return;
    setSending(true);
    setNotice("");
    try {
      await replyToStory(story.id, content);
      setReply("");
      setNotice("Đã gửi vào tin nhắn của người đăng.");
    } catch (error) {
      const message = getApiErrorMessage(error);
      setNotice(message);
      alert(message);
    } finally {
      setSending(false);
    }
  };

  const showReactors = async () => {
    if (reactors) {
      setReactors(null);
      return;
    }
    setLoadingReactors(true);
    setNotice("");
    try {
      const list = await getStoryReactions(story.id);
      setReactors(Array.isArray(list) ? list : []);
    } catch (error) {
      setNotice(getApiErrorMessage(error));
    } finally {
      setLoadingReactors(false);
    }
  };

  return (
    <div
      className="story-interaction-dock"
      onClick={(event) => event.stopPropagation()}
      onPointerDown={(event) => event.stopPropagation()}
    >
      {isOwn ? (
        <button type="button" className="story-reaction-summary" onClick={showReactors}>
          {loadingReactors
            ? "Đang tải..."
            : `${reactionCounts(story).reduce((sum, item) => sum + item.count, 0)} lượt cảm xúc`}
        </button>
      ) : (
        <div className="story-reaction-choices" role="group" aria-label="Cảm xúc tin">
          {REACTIONS.map((item) => (
            <button
              key={item.type}
              type="button"
              className={story.currentUserReaction === item.type ? "selected" : ""}
              aria-label={item.label}
              onClick={() => react(item.type)}
            >
              {item.emoji}
            </button>
          ))}
        </div>
      )}

      {isOwn && reactors && (
        <ul className="story-reactor-list">
          {reactors.length === 0 && <li>Chưa có ai thả cảm xúc.</li>}
          {reactors.map((item) => {
            const user = toUserView(item.user);
            return (
              <li key={user?.id}>
                <span>{reactionOf(item.reactionType)?.emoji}</span>
                <strong>{user?.fullName || user?.email || "Người dùng"}</strong>
              </li>
            );
          })}
        </ul>
      )}

      {!isOwn && (
        <form className="story-reply-form" onSubmit={sendReply}>
          <input
            value={reply}
            maxLength={2000}
            placeholder="Trả lời tin, sẽ gửi vào tin nhắn..."
            onChange={(event) => setReply(event.target.value)}
          />
          <button type="button" disabled={sending || !reply.trim()} onClick={sendReply}>
            Gửi
          </button>
        </form>
      )}
      {notice && <p className="story-interaction-notice">{notice}</p>}
    </div>
  );
}

export default StoryInteractions;
