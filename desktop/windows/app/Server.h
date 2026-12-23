#pragma once

/// Answers the input method in every app, over a pipe only this user's programs can open.
namespace server {
/// Starts listening on a thread of its own. False when the pipe can't be made.
bool start();
} // namespace server
