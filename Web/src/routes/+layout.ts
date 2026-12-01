export const prerender = true;

// Client-only: every view reads localStorage and talks to the robot, so there is nothing to
// render ahead of time beyond an empty shell.
export const ssr = false;
