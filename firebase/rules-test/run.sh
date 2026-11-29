#!/bin/sh
# The standalone Firebase CLI replaces `node` on the PATH with itself, so find the real one first.
exec "${NODE_BIN:-node}" --test rules.test.js
