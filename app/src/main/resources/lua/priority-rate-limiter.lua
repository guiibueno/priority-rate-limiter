-- Priority-aware hierarchical token bucket rate limiter.
--
-- KEYS[1]    = global bucket key (e.g. "rl:{key}:global")
-- KEYS[2..N] = per-flow bucket keys, in the same order as the flows array in ARGV[4]
--              (e.g. "rl:{key}:flow:{name}"). All keys must share the same hash tag
--              so they live on the same Redis Cluster node.
--
-- ARGV[1] = now (epoch millis)
-- ARGV[2] = global bucket capacity (tokens)
-- ARGV[3] = global bucket refill rate (tokens per second)
-- ARGV[4] = JSON array of flows: [{name, weight, priority, capacity, rate}, ...]
-- ARGV[5] = name of the flow making this request
--
-- Each flow has its own bucket sized as a percentage (weight) of the global
-- capacity/rate. A request is allowed either from the flow's own bucket
-- (its guaranteed share) or, if that is exhausted, by borrowing from the
-- global bucket as long as doing so does not eat into the share currently
-- being used by higher-priority flows (lower "priority" number = higher
-- priority). A higher-priority flow whose bucket is full is considered idle
-- and its whole share becomes lendable.

local now = tonumber(ARGV[1])
local globalCapacity = tonumber(ARGV[2])
local globalRate = tonumber(ARGV[3]) / 1000 -- tokens per ms
local flows = cjson.decode(ARGV[4])
local requestFlow = ARGV[5]

local function refill(key, capacity, ratePerMs)
  local data = redis.call("HMGET", key, "tokens", "last")
  local tokens = tonumber(data[1])
  local last = tonumber(data[2])

  if tokens == nil then
    tokens = capacity
    last = now
  end

  local elapsed = math.max(0, now - last)
  tokens = math.min(capacity, tokens + elapsed * ratePerMs)

  return tokens
end

-- Refill global bucket
local globalTokens = refill(KEYS[1], globalCapacity, globalRate)

-- Refill all flow buckets
local flowTokens = {}
local flowByName = {}
for i = 1, #flows do
  local f = flows[i]
  flowByName[f.name] = f
  flowTokens[f.name] = refill(KEYS[i + 1], f.capacity, f.rate / 1000)
end

local current = flowByName[requestFlow]
if current == nil then
  return cjson.encode({
    allowed = false,
    limit = globalCapacity,
    remaining = math.max(0, math.floor(tonumber(globalTokens) or 0)),
    retryAfter = 0,
    source = "unknown_flow"
  })
end

local ownTokens = flowTokens[requestFlow]
local allowed = false
local source = "denied"

if ownTokens >= 1 and globalTokens >= 1 then
  -- Reservation path: consume from the flow's own guaranteed share
  ownTokens = ownTokens - 1
  globalTokens = globalTokens - 1
  flowTokens[requestFlow] = ownTokens
  allowed = true
  source = "own"
elseif globalTokens >= 1 then
  -- Borrow path: flow exhausted its own share, try idle global capacity
  -- without taking tokens currently being used by higher-priority flows.
  -- A higher-priority flow whose bucket is full has no current demand, so
  -- its whole share is treated as idle and lendable.
  local protected = 0
  for i = 1, #flows do
    local f = flows[i]
    if f.priority < current.priority then
      protected = protected + math.max(0, f.capacity - flowTokens[f.name])
    end
  end

  local available = globalTokens - protected
  if available >= 1 then
    globalTokens = globalTokens - 1
    allowed = true
    source = "borrowed"
  end
end

-- Persist global bucket state
redis.call("HSET", KEYS[1], "tokens", globalTokens, "last", now)
redis.call("EXPIRE", KEYS[1], 60)

-- Persist all flow bucket states
for i = 1, #flows do
  local f = flows[i]
  redis.call("HSET", KEYS[i + 1], "tokens", flowTokens[f.name], "last", now)
  redis.call("EXPIRE", KEYS[i + 1], 60)
end

-- retryAfter is expressed in milliseconds
local retryAfter = 0
if not allowed then
  if globalTokens < 1 and globalRate > 0 then
    retryAfter = math.ceil((1 - globalTokens) / globalRate)
  elseif current.rate > 0 then
    retryAfter = math.ceil((1 - ownTokens) / (current.rate / 1000))
  else
    retryAfter = 1000
  end
end

local remaining = math.min(
  globalCapacity,
  math.max(0, math.floor(tonumber(globalTokens) or 0))
)

return cjson.encode({
  allowed = allowed,
  limit = globalCapacity,
  remaining = remaining,
  retryAfter = retryAfter,
  source = source
})
