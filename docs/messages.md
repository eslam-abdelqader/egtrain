# messages.json

Lives in its own repository: [eslam-abdelqader/egtrain-notifications](https://github.com/eslam-abdelqader/egtrain-notifications).

Broadcast messages that the app shows as a local notification. The app reads this file in the same
background check it uses for `version.json` (about every 6 hours, only when the device has a network),
and posts a notification for each message whose `id` it has not shown before.

You do not need to edit this file by hand: open the admin page (https://eslam-abdelqader.github.io/egtrain/admin.html),
type the message and press send. The admin page commits only to this file, and the token it uses only needs
Contents read and write on the egtrain-notifications repository, so it cannot touch the app repository.

## Shape

```json
{
  "messages": [
    {
      "id": "m-1797131649000",
      "title": "EG.Train",
      "body": "اتضافت محطات جديدة على خط القاهرة - الإسكندرية",
      "created": "2026-12-12T05:40:00.000Z",
      "expires": "2026-12-19T05:40:00Z",
      "url": "https://github.com/eslam-abdelqader/egtrain/releases/tag/v1.3"
    }
  ]
}
```

| field | required | meaning |
| --- | --- | --- |
| `id` | yes | Unique per message. A device shows a given id once and never again, so never reuse an id for a new message. The admin page generates it from the send time. |
| `title` | no | Notification title. Defaults to `EG.Train`. |
| `body` | yes | Notification text. Messages with an empty body are skipped. |
| `created` | no | When it was written. Shown in the admin page only; the app ignores it. |
| `expires` | no | `YYYY-MM-DD` (end of that day, UTC) or `YYYY-MM-DDTHH:MM:SSZ`. After this moment the app ignores the message. Empty means it never expires. A malformed value is treated as expired, so a typo never reaches anyone. |
| `url` | no | An `https://` link to open when the notification is tapped. Without it, tapping opens the app. |

## Rules the app applies

- Newest first is the convention; the app does not care about order.
- At most 3 messages are posted per check.
- A message already shown on the device is never shown again, even if it is still live.
- Expired messages are ignored.
- The file is fetched with a cache-busting query, so a change is picked up on the next check.

## Who can send

Only someone with a GitHub token that can write to the egtrain-notifications repository. The admin page keeps that token
in the browser it was entered in; it is never part of the page itself.
