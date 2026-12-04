package com.sportivo.callup.domain;

/** Not visible to players; the coach can change players; no line-up yet. */
final class Draft implements CallUpState {

    @Override
    public CallUpState saveDraft(CallUp callUp) {
        return this;
    }

    @Override
    public CallUpState publish(CallUp callUp) {
        callUp.checkSquadSize(CallUp.MIN_PLAYERS, CallUp.MAX_PLAYERS); // UC-10
        callUp.checkMeetingBeforeKickOff();
        return new Published();
    }

    @Override
    public boolean canChangePlayers() {
        return true;
    }

    @Override
    public boolean visibleToPlayers() {
        return false;
    }

    @Override
    public CallUpStatus status() {
        return CallUpStatus.DRAFT;
    }
}
