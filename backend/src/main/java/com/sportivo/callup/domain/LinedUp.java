package com.sportivo.callup.domain;

/** Visible with starters; players change only through the line-up, which can be edited and republished. */
final class LinedUp implements CallUpState {

    @Override
    public CallUpState publishLineUp(CallUp callUp) {
        callUp.checkElevenStartersAndOneGoalkeeper();
        callUp.checkOnlyCalledUpPlayersInLineUp();
        return this;
    }

    @Override
    public CallUpStatus status() {
        return CallUpStatus.LINED_UP;
    }
}
