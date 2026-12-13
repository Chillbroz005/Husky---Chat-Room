const batchSize = 250;
const maxBatches = 20;

export async function purgeRetention(db, cutoff) {
  const messages = db.prepare(`DELETE FROM retained_messages WHERE message_id IN (
    SELECT message_id FROM retained_messages
    WHERE hold_reference IS NULL AND retain_until <= ?
    ORDER BY retain_until LIMIT ${batchSize}
  )`).bind(cutoff);
  const registrations = db.prepare(`DELETE FROM retained_registrations WHERE account_id IN (
    SELECT account_id FROM retained_registrations
    WHERE hold_reference IS NULL AND retain_until <= ?
    ORDER BY retain_until LIMIT ${batchSize}
  )`).bind(cutoff);
  for (let batch = 0; batch < maxBatches; batch++) {
    const results = await db.batch([messages, registrations]);
    if (results.every(result => result.meta.changes < batchSize)) return;
  }
  console.warn('Retention purge batch limit reached. Check for overdue archive records.');
}

export default {
  async scheduled(controller, env) {
    await purgeRetention(env.RETENTION_DB, controller.scheduledTime);
  }
};
