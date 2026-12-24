// Permanently retired. Never issue transport tokens, including to older clients.
Deno.serve(() => new Response(null, {status:410,headers:{"Cache-Control":"no-store"}}));
