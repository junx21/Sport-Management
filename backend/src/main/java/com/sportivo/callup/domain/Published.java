package com.sportivo.callup.domain;

/** Visible; the coach can still change players (republishing notifies only the affected ones). */
final class Published implements CallUpState {

    @Override
    public CallUpState publish(CallUp callUp) { // republish after changes
        callUp.checkSquadSize(CallUp.MIN_PLAYERS, CallUp.MAX_PLAYERS);
        callUp.checkMeetingBeforeKickOff();
        return this;
    }

    @Override
    public CallUpState publishLineUp(CallUp callUp) {
        callUp.checkElevenStartersAndOneGoalkeeper(); // UC-11
        callUp.checkOnlyCalledUpPlayersInLineUp();
        return new LinedUp();
    }

    @Override
    public boolean canChangePlayers() {
        return true;
    }

    @Override
    public CallUpStatus status() {
        return CallUpStatus.PUBLISHED;
    }
}
