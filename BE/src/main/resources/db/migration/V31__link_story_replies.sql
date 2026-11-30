ALTER TABLE direct_messages
    ADD COLUMN story_id BIGINT NULL AFTER reply_to_message_id,
    ADD CONSTRAINT fk_direct_messages_story FOREIGN KEY (story_id) REFERENCES stories (id) ON DELETE SET NULL;
