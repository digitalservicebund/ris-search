---
title: Rate limiting
---

# Rate limiting

To ensure fair usage and protect our infrastructure from abuse, we enforce rate limits on incoming requests.

## Rate limit policy

- **Requests per minute (RPM):** Each client IP is allowed about **600 requests per minute**. The limit is enforced per server instance, so the exact number of requests before you are limited can vary. Plan for 600 requests per minute and don't rely on getting more.
- Requests exceeding this limit receive a **429 Too Many Requests** response.
- The `Retry-After` header of that response contains the number of seconds to wait before sending the next request.

## Best practices to avoid rate limiting

- When you receive a 429 response, wait for the number of seconds given in the `Retry-After` header before retrying. If the retry receives another 429 response, wait again for the number of seconds given in its `Retry-After` header.
- Implement **exponential backoff** for other temporary errors.
- Optimize API usage by **caching** responses where applicable.
